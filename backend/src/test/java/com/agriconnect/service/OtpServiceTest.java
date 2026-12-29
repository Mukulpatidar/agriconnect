package com.agriconnect.service;

import com.agriconnect.dto.Dtos.OtpResponse;
import com.agriconnect.entity.OtpVerification;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.OtpVerificationRepository;
import com.agriconnect.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OtpServiceTest {

    private final List<OtpVerification> store = new ArrayList<>();
    private final AtomicReference<String> lastSentOtp = new AtomicReference<>();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private Instant nowInstant;
    private Clock clock;
    private OtpVerificationRepository repo;
    private UserRepository users;
    private OtpProvider capturingProvider;
    private OtpService service;

    @BeforeEach
    void setup() {
        store.clear();
        lastSentOtp.set(null);
        nowInstant = Instant.parse("2026-12-29T10:00:00Z");
        clock = new Clock() {
            @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
            @Override public Clock withZone(ZoneId zone) { return this; }
            @Override public Instant instant() { return nowInstant; }
        };

        repo = mock(OtpVerificationRepository.class);
        when(repo.save(any(OtpVerification.class))).thenAnswer(inv -> {
            OtpVerification o = inv.getArgument(0);
            if (o.getId() == null) {
                o.setId((long) (store.size() + 1));
                store.add(o);
            }
            return o;
        });
        when(repo.findTopByMobileOrderByCreatedAtDescIdDesc(anyString())).thenAnswer(inv -> {
            String mobile = inv.getArgument(0);
            return store.stream()
                    .filter(o -> o.getMobile().equals(mobile))
                    .max(Comparator.comparing(OtpVerification::getCreatedAt).thenComparing(OtpVerification::getId));
        });
        when(repo.findTopByMobileAndVerifiedTrueAndConsumedFalseOrderByVerifiedAtDescIdDesc(anyString())).thenAnswer(inv -> {
            String mobile = inv.getArgument(0);
            return store.stream()
                    .filter(o -> o.getMobile().equals(mobile) && o.isVerified() && !o.isConsumed())
                    .max(Comparator.comparing(OtpVerification::getVerifiedAt).thenComparing(OtpVerification::getId));
        });
        when(repo.countByMobileAndCreatedAtAfter(anyString(), any(LocalDateTime.class))).thenAnswer(inv -> {
            String mobile = inv.getArgument(0);
            LocalDateTime since = inv.getArgument(1);
            return store.stream()
                    .filter(o -> o.getMobile().equals(mobile) && o.getCreatedAt().isAfter(since))
                    .count();
        });

        users = mock(UserRepository.class);
        when(users.findByMobile(anyString())).thenReturn(List.of());

        capturingProvider = new OtpProvider() {
            @Override public boolean isConfigured() { return true; }
            @Override public String providerName() { return "DEV_CONSOLE"; }
            @Override public void sendOtp(String mobile, String otp) { lastSentOtp.set(otp); }
        };

        service = new OtpService(repo, capturingProvider, encoder, users, clock);
    }

    @Test
    void correctOtpVerifiesAndIsNeverReturnedInResponse() {
        OtpResponse req = service.requestOtp("9876543210");
        String otp = lastSentOtp.get();
        assertThat(otp).matches("\\d{6}");
        assertThat(req.message()).doesNotContain(otp);
        assertThat(req.devOtpNote()).doesNotContain(otp);
        assertThat(store.get(0).getOtpHash()).isNotEqualTo(otp);

        OtpResponse verify = service.verifyOtp("9876543210", otp);
        assertThat(verify.message()).containsIgnoringCase("verified");
        assertThat(service.consumeVerifiedOtpIfPresent("9876543210")).isTrue();
        assertThat(service.consumeVerifiedOtpIfPresent("9876543210")).isFalse();
    }

    @Test
    void expiredOtpIsRejected() {
        service.requestOtp("9876543210");
        String otp = lastSentOtp.get();

        // Advance past 5-minute expiry
        nowInstant = nowInstant.plusSeconds(5 * 60 + 1);
        assertThatThrownBy(() -> service.verifyOtp("9876543210", otp))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void threeWrongAttemptsLockOtp() {
        service.requestOtp("9876543210");
        String otp = lastSentOtp.get();
        String wrong = otp.equals("000000") ? "111111" : "000000";

        assertThatThrownBy(() -> service.verifyOtp("9876543210", wrong))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("2 attempt");
        assertThatThrownBy(() -> service.verifyOtp("9876543210", wrong))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("1 attempt");
        assertThatThrownBy(() -> service.verifyOtp("9876543210", wrong))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));

        // Even correct OTP is now rejected because it is locked
        assertThatThrownBy(() -> service.verifyOtp("9876543210", otp))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("locked");
    }

    @Test
    void resendCooldownEnforced() {
        service.requestOtp("9876543210");
        nowInstant = nowInstant.plusSeconds(30);
        assertThatThrownBy(() -> service.requestOtp("9876543210"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS))
                .hasMessageContaining("wait");

        nowInstant = nowInstant.plusSeconds(31);
        OtpResponse second = service.requestOtp("9876543210");
        assertThat(second.message()).contains("OTP sent");
    }

    @Test
    void hourlyRateLimitEnforced() {
        for (int i = 0; i < 5; i++) {
            service.requestOtp("9876543210");
            nowInstant = nowInstant.plusSeconds(61);
        }
        assertThatThrownBy(() -> service.requestOtp("9876543210"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS))
                .hasMessageContaining("Too many OTP requests");
    }

    @Test
    void prodWithoutSmsKeysReturnsNotConfiguredError() {
        SmsOtpProvider unconfigured = new SmsOtpProvider("", "", "", "");
        assertThat(unconfigured.isConfigured()).isFalse();

        OtpService prodService = new OtpService(repo, unconfigured, encoder, users, clock);
        assertThatThrownBy(() -> prodService.requestOtp("9876543210"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE))
                .hasMessageContaining("not configured");
    }
}
