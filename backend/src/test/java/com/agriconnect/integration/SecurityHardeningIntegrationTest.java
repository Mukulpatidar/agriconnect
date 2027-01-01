package com.agriconnect.integration;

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
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SecurityHardeningIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void wrongPasswordAndInvalidJwtRejectedAndSecurityHeadersPresent() throws Exception {
        String id = UUID.randomUUID().toString();
        String email = "sec-auth-" + id + "@example.com";
        register(email, "FARMER", "9876543211");

        // Wrong password rejected
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "WrongPass@999"))))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));

        // Invalid JWT rejected on private endpoint
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminBlockedFromAllAdminApis() throws Exception {
        String id = UUID.randomUUID().toString();
        String farmerToken = register("sec-farmer-" + id + "@example.com", "FARMER", "9876543212");

        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/reports").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/mandi-prices/refresh").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationRejectsNegativeQuantityNegativePriceAndInvalidMobile() throws Exception {
        String id = UUID.randomUUID().toString();
        String farmerToken = register("sec-val-" + id + "@example.com", "FARMER", "9876543213");

        // Invalid mobile number
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bad Mobile",
                                "email", "bad-mob-" + id + "@example.com",
                                "password", "Valid@1234",
                                "mobile", "12345",
                                "role", "FARMER",
                                "district", "Indore"
                        ))))
                .andExpect(status().isBadRequest());

        // Negative quantity
        mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cropName", "Wheat",
                                "quantityQuintals", -5,
                                "expectedPricePerQuintal", 2400,
                                "district", "Indore"
                        ))))
                .andExpect(status().isBadRequest());

        // Negative price
        mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cropName", "Wheat",
                                "quantityQuintals", 10,
                                "expectedPricePerQuintal", -100,
                                "district", "Indore"
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void contactDetailsHiddenWhenSharingDisabled() throws Exception {
        String id = UUID.randomUUID().toString();
        String farmerToken = register("sec-priv-f-" + id + "@example.com", "FARMER", "9876543214");
        String buyerToken = register("sec-priv-b-" + id + "@example.com", "BUYER", "9876543215");

        long farmerId = objectMapper.readTree(
                mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + farmerToken))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("id").asLong();

        // Turn contact sharing OFF
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Private Farmer",
                                "mobile", "9876543214",
                                "district", "Indore",
                                "preferredLanguage", "Hindi",
                                "contactSharing", false
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/{id}/contact", farmerId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
    }

    private String register(String email, String role, String mobile) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Security Test User",
                                "email", email,
                                "password", "Test@1234",
                                "mobile", mobile,
                                "role", role,
                                "district", "Indore"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
