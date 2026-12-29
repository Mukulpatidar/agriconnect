package com.agriconnect.integration;

import com.agriconnect.entity.OtpVerification;
import com.agriconnect.repository.OtpVerificationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class OtpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OtpVerificationRepository otps;

    @Test
    void otpRequestHashesInDbNeverLeaksInResponseEnforcesCooldownAndLock() throws Exception {
        String mobile = "9876501234";

        // 1. Request OTP succeeds and response contains NO 6-digit OTP
        MvcResult reqRes = mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobile", mobile))))
                .andExpect(status().isOk())
                .andReturn();
        String body = reqRes.getResponse().getContentAsString();
        assertThat(body).doesNotMatch(".*\\b\\d{6}\\b.*");

        // Stored hashed (BCrypt) in DB
        OtpVerification stored = otps.findTopByMobileOrderByCreatedAtDescIdDesc(mobile).orElseThrow();
        assertThat(stored.getOtpHash()).startsWith("$2");

        // 2. Immediate resend blocked by 60s cooldown (429)
        mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobile", mobile))))
                .andExpect(status().isTooManyRequests());

        // 3. Three wrong verify attempts lock the OTP (3rd returns 429)
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobile", mobile, "otp", "000000"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobile", mobile, "otp", "000001"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mobile", mobile, "otp", "000002"))))
                .andExpect(status().isTooManyRequests());

        OtpVerification afterLock = otps.findTopByMobileOrderByCreatedAtDescIdDesc(mobile).orElseThrow();
        assertThat(afterLock.isLocked()).isTrue();
        assertThat(afterLock.getAttempts()).isEqualTo(3);
    }
}
