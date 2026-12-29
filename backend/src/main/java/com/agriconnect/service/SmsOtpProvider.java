package com.agriconnect.service;

import com.agriconnect.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Production SMS OTP provider skeleton (MSG91 / Twilio ready).
 * Reads credentials strictly from environment variables.
 * Never fakes sending SMS and never logs the OTP value.
 */
@Component
@Profile("!dev")
public class SmsOtpProvider implements OtpProvider {
    private static final Logger log = LoggerFactory.getLogger(SmsOtpProvider.class);

    private final String provider;
    private final String apiKey;
    private final String senderId;
    private final String templateId;

    public SmsOtpProvider(
            @Value("${app.otp.sms.provider:}") String provider,
            @Value("${app.otp.sms.api-key:}") String apiKey,
            @Value("${app.otp.sms.sender-id:}") String senderId,
            @Value("${app.otp.sms.template-id:}") String templateId) {
        this.provider = safeTrim(provider).toUpperCase(Locale.ROOT);
        this.apiKey = safeTrim(apiKey);
        this.senderId = safeTrim(senderId);
        this.templateId = safeTrim(templateId);
    }

    @Override
    public boolean isConfigured() {
        if (provider.isEmpty() || apiKey.isEmpty() || senderId.isEmpty()) {
            return false;
        }
        if ("MSG91".equals(provider) && templateId.isEmpty()) {
            return false;
        }
        return "MSG91".equals(provider) || "TWILIO".equals(provider);
    }

    @Override
    public String providerName() {
        return provider.isEmpty() ? "UNCONFIGURED" : provider;
    }

    @Override
    public void sendOtp(String mobile, String otp) {
        if (!isConfigured()) {
            throw ApiException.serviceUnavailable(
                    "OTP service not configured. SMS provider credentials are missing. / OTP सेवा कॉन्फ़िगर नहीं है। SMS प्रदाता सेटिंग्स उपलब्ध नहीं हैं।"
            );
        }
        String last4 = mobile != null && mobile.length() >= 4 ? mobile.substring(mobile.length() - 4) : "****";
        // Integration point for live HTTP call to MSG91 (https://control.msg91.com/api/v5/otp)
        // or Twilio (https://api.twilio.com/2010-04-01/Accounts/{SID}/Messages.json).
        // Intentionally never logs OTP and never fakes success before the live provider account is wired.
        log.warn("SMS provider {} configured for mobile ending {}, but live gateway HTTP call is not enabled yet.", provider, last4);
        throw ApiException.serviceUnavailable(
                "OTP service not configured for live SMS dispatch yet. / लाइव SMS भेजने के लिए OTP सेवा अभी चालू नहीं है।"
        );
    }

    private String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
