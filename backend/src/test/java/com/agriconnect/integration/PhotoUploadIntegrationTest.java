package com.agriconnect.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class PhotoUploadIntegrationTest {

    @TempDir
    static Path tempUploadDir;

    @DynamicPropertySource
    static void registerUploadDir(DynamicPropertyRegistry registry) {
        registry.add("app.upload.dir", () -> tempUploadDir.toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // Minimal valid PNG header + bytes
    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    // Minimal valid JPEG header + bytes
    private static final byte[] VALID_JPEG = new byte[]{
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
            0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
    };

    @Test
    void listingPhotoUploadValidationOwnershipLimitAndDelete() throws Exception {
        String runId = UUID.randomUUID().toString();
        String ownerToken = registerAndLogin("photo-owner-" + runId + "@example.com", "FARMER");
        String otherFarmerToken = registerAndLogin("photo-other-" + runId + "@example.com", "FARMER");

        long listingId = createListing(ownerToken);

        // 1. Valid PNG upload succeeds and appears in photo list and listing detail
        MockMultipartFile png = new MockMultipartFile("file", "crop.png", "image/png", VALID_PNG);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(png)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode uploaded = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        long photoId = uploaded.get("id").asLong();
        String photoUrl = uploaded.get("photoUrl").asText();
        assertThat(photoUrl).startsWith("/uploads/listings/").endsWith(".png");

        // File exists on disk and is served via /uploads/**
        Path storedPath = tempUploadDir.resolve(photoUrl.substring("/uploads/".length()));
        assertThat(Files.exists(storedPath)).isTrue();
        mockMvc.perform(get(photoUrl)).andExpect(status().isOk());

        // Listed in GET /api/listings/{id}/photos
        MvcResult listResult = mockMvc.perform(get("/api/listings/{id}/photos", listingId))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode photos = objectMapper.readTree(listResult.getResponse().getContentAsString());
        assertThat(photos).hasSize(1);
        assertThat(photos.get(0).get("photoUrl").asText()).isEqualTo(photoUrl);

        // Included in GET /api/listings/{id}
        MvcResult detailResult = mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(detailResult.getResponse().getContentAsString()).get("photos")).hasSize(1);

        // 2. Wrong file type rejected
        MockMultipartFile txt = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(txt)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());

        // 3. Disguised non-image file (.jpg extension, text bytes) rejected
        MockMultipartFile fakeJpg = new MockMultipartFile("file", "fake.jpg", "image/jpeg", "not-a-real-image".getBytes());
        mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(fakeJpg)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());

        // 4. Oversized file (> 5 MB) rejected
        byte[] oversized = new byte[5 * 1024 * 1024 + 1024];
        System.arraycopy(VALID_JPEG, 0, oversized, 0, VALID_JPEG.length);
        MockMultipartFile bigFile = new MockMultipartFile("file", "huge.jpg", "image/jpeg", oversized);
        mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(bigFile)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());

        // 5. Non-owner cannot upload or delete (403)
        mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(png)
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/listings/{id}/photos/{photoId}", listingId, photoId)
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        // 6. Legacy URL-photo record still works (counts toward max 5)
        mockMvc.perform(post("/api/listings/{id}/photos", listingId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("photoUrl", "https://example.com/wheat.jpg"))))
                .andExpect(status().isCreated());

        // Fill up to 5 photos total (currently 2)
        for (int i = 0; i < 3; i++) {
            MockMultipartFile extra = new MockMultipartFile("file", "p" + i + ".jpg", "image/jpeg", VALID_JPEG);
            mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                            .file(extra)
                            .header("Authorization", "Bearer " + ownerToken))
                    .andExpect(status().isCreated());
        }

        // 6th photo rejected
        mockMvc.perform(multipart("/api/listings/{id}/photos/upload", listingId)
                        .file(new MockMultipartFile("file", "sixth.jpg", "image/jpeg", VALID_JPEG))
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());

        // 7. Owner deletes uploaded photo -> removed from DB and disk
        mockMvc.perform(delete("/api/listings/{id}/photos/{photoId}", listingId, photoId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        assertThat(Files.exists(storedPath)).isFalse();

        MvcResult afterDelete = mockMvc.perform(get("/api/listings/{id}/photos", listingId))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(afterDelete.getResponse().getContentAsString())).hasSize(4);
    }

    @Test
    void requirementPhotoUploadAndOwnerDeleteWork() throws Exception {
        String runId = UUID.randomUUID().toString();
        String buyerToken = registerAndLogin("req-photo-buyer-" + runId + "@example.com", "BUYER");
        String otherToken = registerAndLogin("req-photo-other-" + runId + "@example.com", "BUYER");

        long reqId = createRequirement(buyerToken);
        MockMultipartFile jpg = new MockMultipartFile("file", "sample.jpg", "image/jpeg", VALID_JPEG);

        MvcResult uploadResult = mockMvc.perform(multipart("/api/requirements/{id}/photos/upload", reqId)
                        .file(jpg)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode uploaded = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
        long photoId = uploaded.get("id").asLong();
        String photoUrl = uploaded.get("photoUrl").asText();
        assertThat(photoUrl).startsWith("/uploads/requirements/").endsWith(".jpg");

        mockMvc.perform(delete("/api/requirements/{id}/photos/{photoId}", reqId, photoId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/requirements/{id}/photos/{photoId}", reqId, photoId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isNoContent());

        MvcResult afterDelete = mockMvc.perform(get("/api/requirements/{id}/photos", reqId))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(afterDelete.getResponse().getContentAsString())).isEmpty();
    }

    private String registerAndLogin(String email, String role) throws Exception {
        String mobile = "9" + String.format("%09d", Math.abs(email.hashCode()) % 1_000_000_000);
        Map<String, Object> body = Map.of(
                "name", "Test User",
                "email", email,
                "password", "Test@1234",
                "mobile", mobile,
                "role", role,
                "district", "Indore"
        );
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private long createListing(String farmerToken) throws Exception {
        Map<String, Object> body = Map.of(
                "cropName", "Wheat",
                "quantityQuintals", 10,
                "expectedPricePerQuintal", 2400,
                "district", "Indore"
        );
        MvcResult result = mockMvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createRequirement(String buyerToken) throws Exception {
        Map<String, Object> body = Map.of(
                "cropName", "Wheat",
                "requiredQuantityQuintals", 20,
                "targetPricePerQuintal", 2350,
                "deliveryDistrict", "Indore"
        );
        MvcResult result = mockMvc.perform(post("/api/requirements")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
