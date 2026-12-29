package com.agriconnect.service;

/**
 * Provider boundary for OTP delivery.
 * DevOtpProvider (dev profile only) logs to backend console.
 * SmsOtpProvider (non-dev profiles) reads SMS provider credentials from environment variables.
 */
public interface OtpProvider {
    boolean isConfigured();
    String providerName();
    void sendOtp(String mobile, String otp);
}
