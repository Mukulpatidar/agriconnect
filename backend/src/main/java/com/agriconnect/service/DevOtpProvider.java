package com.agriconnect.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Development-only OTP provider. Active ONLY in the "dev" Spring profile.
 * Never activates in "prod". Never returns OTP in API responses.
 */
@Component
@Profile("dev")
public class DevOtpProvider implements OtpProvider {
    private static final Logger log = LoggerFactory.getLogger(DevOtpProvider.class);

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public String providerName() {
        return "DEV_CONSOLE";
    }

    @Override
    public void sendOtp(String mobile, String otp) {
        String last4 = mobile != null && mobile.length() >= 4 ? mobile.substring(mobile.length() - 4) : "****";
        log.info("[DEV ONLY] OTP for mobile ending {}: {} (valid 5 min; dev profile only — never sent or logged in prod)", last4, otp);
    }
}
