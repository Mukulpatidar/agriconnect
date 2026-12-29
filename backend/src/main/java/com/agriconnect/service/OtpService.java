package com.agriconnect.service;

import com.agriconnect.dto.Dtos.OtpResponse;
import com.agriconnect.entity.OtpVerification;
import com.agriconnect.entity.User;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.OtpVerificationRepository;
import com.agriconnect.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class OtpService {
    public static final int OTP_EXPIRY_MINUTES = 5;
    public static final int MAX_VERIFY_ATTEMPTS = 3;
    public static final int RESEND_COOLDOWN_SECONDS = 60;
    public static final int MAX_REQUESTS_PER_HOUR = 5;
    public static final int VERIFIED_REGISTRATION_WINDOW_MINUTES = 30;

    private final OtpVerificationRepository otps;
    private final OtpProvider provider;
    private final PasswordEncoder encoder;
    private final UserRepository users;
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;

    @Autowired
    public OtpService(OtpVerificationRepository otps, OtpProvider provider, PasswordEncoder encoder, UserRepository users) {
        this(otps, provider, encoder, users, Clock.systemDefaultZone());
    }

    public OtpService(OtpVerificationRepository otps, OtpProvider provider, PasswordEncoder encoder, UserRepository users, Clock clock) {
        this.otps = otps;
        this.provider = provider;
        this.encoder = encoder;
        this.users = users;
        this.clock = clock;
    }

    @Transactional
    public OtpResponse requestOtp(String mobile) {
        if (!provider.isConfigured()) {
            throw ApiException.serviceUnavailable(
                    "OTP service not configured. SMS provider credentials are missing. / OTP सेवा कॉन्फ़िगर नहीं है। SMS प्रदाता सेटिंग्स उपलब्ध नहीं हैं।"
            );
        }

        LocalDateTime now = LocalDateTime.now(clock);

        long requestsLastHour = otps.countByMobileAndCreatedAtAfter(mobile, now.minusHours(1));
        if (requestsLastHour >= MAX_REQUESTS_PER_HOUR) {
            throw ApiException.tooManyRequests(
                    "Too many OTP requests. Please try again after 1 hour. / बहुत अधिक OTP अनुरोध। कृपया 1 घंटे बाद फिर कोशिश करें।"
            );
        }

        Optional<OtpVerification> latestOpt = otps.findTopByMobileOrderByCreatedAtDescIdDesc(mobile);
        if (latestOpt.isPresent()) {
            long secondsSinceLast = Duration.between(latestOpt.get().getCreatedAt(), now).getSeconds();
            if (secondsSinceLast < RESEND_COOLDOWN_SECONDS) {
                long wait = RESEND_COOLDOWN_SECONDS - Math.max(0, secondsSinceLast);
                throw ApiException.tooManyRequests(
                        "Please wait " + wait + "s before requesting another OTP. / नया OTP मँगवाने से पहले कृपया " + wait + " सेकंड प्रतीक्षा करें।"
                );
            }
        }

        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpVerification record = new OtpVerification();
        record.setMobile(mobile);
        record.setOtpHash(encoder.encode(otp));
        record.setCreatedAt(now);
        record.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
        record.setAttempts(0);
        record.setLocked(false);
        record.setVerified(false);
        record.setConsumed(false);
        otps.save(record);

        provider.sendOtp(mobile, otp);

        // Never return the OTP in any API response.
        String devNote = "DEV_CONSOLE".equals(provider.providerName())
                ? "DEV ONLY: check backend console for OTP"
                : null;
        return new OtpResponse("OTP sent successfully. Valid for 5 minutes. / OTP भेजा गया। यह 5 मिनट तक मान्य है।", devNote);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public OtpResponse verifyOtp(String mobile, String otp) {
        LocalDateTime now = LocalDateTime.now(clock);
        OtpVerification record = otps.findTopByMobileOrderByCreatedAtDescIdDesc(mobile)
                .orElseThrow(() -> ApiException.badRequest(
                        "Invalid or expired OTP. / अमान्य या समाप्त हो चुका OTP।"
                ));

        if (record.isConsumed()) {
            throw ApiException.badRequest(
                    "OTP already used. Please request a new OTP. / यह OTP पहले ही उपयोग हो चुका है। नया OTP मंगाएँ।"
            );
        }
        if (record.isLocked() || record.getAttempts() >= MAX_VERIFY_ATTEMPTS) {
            record.setLocked(true);
            otps.save(record);
            throw ApiException.tooManyRequests(
                    "Too many wrong attempts. OTP is locked. Please request a new OTP. / बहुत अधिक गलत प्रयास। OTP लॉक हो गया है। नया OTP मंगाएँ।"
            );
        }
        if (now.isAfter(record.getExpiresAt())) {
            throw ApiException.badRequest(
                    "OTP has expired. Please request a new OTP. / OTP की समय-सीमा समाप्त हो गई है। नया OTP मंगाएँ।"
            );
        }
        if (!encoder.matches(otp == null ? "" : otp.trim(), record.getOtpHash())) {
            int nextAttempts = record.getAttempts() + 1;
            record.setAttempts(nextAttempts);
            if (nextAttempts >= MAX_VERIFY_ATTEMPTS) {
                record.setLocked(true);
                otps.save(record);
                throw ApiException.tooManyRequests(
                        "Too many wrong attempts. OTP is locked. Please request a new OTP. / बहुत अधिक गलत प्रयास। OTP लॉक हो गया है। नया OTP मंगाएँ।"
                );
            }
            otps.save(record);
            int remaining = MAX_VERIFY_ATTEMPTS - nextAttempts;
            throw ApiException.badRequest(
                    "Wrong OTP. " + remaining + " attempt(s) remaining. / गलत OTP। " + remaining + " प्रयास शेष हैं।"
            );
        }

        record.setVerified(true);
        record.setVerifiedAt(now);
        otps.save(record);

        List<User> matchingUsers = users.findByMobile(mobile);
        for (User u : matchingUsers) {
            if (!u.getPhoneVerified()) {
                u.setPhoneVerified(true);
                users.save(u);
            }
        }
        return new OtpResponse("Mobile number verified. / मोबाइल नंबर सत्यापित हो गया।", null);
    }

    @Transactional
    public boolean consumeVerifiedOtpIfPresent(String mobile) {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusMinutes(VERIFIED_REGISTRATION_WINDOW_MINUTES);
        Optional<OtpVerification> verified = otps.findTopByMobileAndVerifiedTrueAndConsumedFalseOrderByVerifiedAtDescIdDesc(mobile);
        if (verified.isEmpty()) {
            return false;
        }
        OtpVerification record = verified.get();
        if (record.getVerifiedAt() == null || record.getVerifiedAt().isBefore(cutoff)) {
            return false;
        }
        record.setConsumed(true);
        otps.save(record);
        return true;
    }
}
