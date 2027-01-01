package com.agriconnect.integration;

import com.agriconnect.entity.Role;
import com.agriconnect.entity.User;
import com.agriconnect.repository.UserRepository;
import com.agriconnect.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AdminAuditLogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private JwtService jwt;

    @Test
    void nonAdminBlockedAndAdminActionCreatesAuditLog() throws Exception {
        String id = UUID.randomUUID().toString();
        User farmer = new User();
        farmer.setName("Audit Farmer");
        farmer.setEmail("audit-farmer-" + id + "@example.com");
        farmer.setPasswordHash(encoder.encode("Test@1234"));
        farmer.setMobile("9876543299");
        farmer.setRole(Role.FARMER);
        farmer.setDistrict("Indore");
        users.save(farmer);
        String farmerToken = jwt.generateToken(farmer.getEmail(), Role.FARMER.name());

        mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        User admin = new User();
        admin.setName("Audit Admin");
        admin.setEmail("audit-admin-" + id + "@example.com");
        admin.setPasswordHash(encoder.encode("Admin@1234"));
        admin.setMobile("9876543298");
        admin.setRole(Role.ADMIN);
        admin.setDistrict("Indore");
        users.save(admin);
        String adminToken = jwt.generateToken(admin.getEmail(), Role.ADMIN.name());

        String cropName = "AuditCrop-" + id.substring(0, 8);
        mockMvc.perform(post("/api/admin/crops")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", cropName, "category", "Test"))))
                .andExpect(status().isCreated());

        MvcResult res = mockMvc.perform(get("/api/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode logs = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(logs.isArray()).isTrue();
        boolean found = false;
        for (JsonNode entry : logs) {
            if ("ADD_CROP".equals(entry.path("action").asText())
                    && cropName.equals(entry.path("reason").asText())) {
                found = true;
                break;
            }
        }
        assertThat(found).isTrue();
    }
}
