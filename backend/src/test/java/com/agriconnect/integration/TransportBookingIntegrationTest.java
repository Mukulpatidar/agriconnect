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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class TransportBookingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void providerAcceptRejectRequesterCancelOutsiderForbiddenAndInvalidTransitionRejected() throws Exception {
        String id = UUID.randomUUID().toString();
        String farmerToken = register("tb-f-" + id + "@example.com", "FARMER", "9711111111");
        String providerToken = register("tb-p-" + id + "@example.com", "TRANSPORT_PROVIDER", "9722222222");
        String outsiderToken = register("tb-o-" + id + "@example.com", "FARMER", "9733333333");

        long providerId = myId(providerToken);
        long vehicleId = createVehicle(providerToken);

        // 1. Provider accepts REQUESTED -> CONFIRMED
        long b1 = createBooking(farmerToken, providerId, vehicleId);
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CONFIRMED", b1)
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Invalid transition: CONFIRMED -> CANCELLED rejected (400)
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CANCELLED", b1)
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isBadRequest());

        // 2. Provider rejects REQUESTED -> CANCELLED
        long b2 = createBooking(farmerToken, providerId, vehicleId);
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CANCELLED", b2)
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Invalid transition: CANCELLED -> CONFIRMED rejected (400)
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CONFIRMED", b2)
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isBadRequest());

        // 3. Requester cancels own REQUESTED booking -> CANCELLED; cannot accept it (403)
        long b3 = createBooking(farmerToken, providerId, vehicleId);
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CONFIRMED", b3)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CANCELLED", b3)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // 4. Outsider gets 403
        mockMvc.perform(patch("/api/transport/bookings/{id}/status?status=CANCELLED", b1)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
    }

    private String register(String email, String role, String mobile) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "TB User", "email", email, "password", "Test@1234",
                                "mobile", mobile, "role", role, "district", "Mandsaur"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private long myId(String token) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createVehicle(String providerToken) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/transport/vehicles")
                        .header("Authorization", "Bearer " + providerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "vehicleType", "Mini Truck", "registrationNumber", "MP14TB1234",
                                "loadCapacityQuintals", 30, "serviceAreas", "Mandsaur", "indicativeRatePerKm", 25
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createBooking(String farmerToken, long providerId, long vehicleId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/transport/bookings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "providerId", providerId, "vehicleId", vehicleId,
                                "pickupLocation", "Daloda", "deliveryLocation", "Mandsaur",
                                "bookingDate", "2027-01-05", "agreedCost", 800
                        ))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
