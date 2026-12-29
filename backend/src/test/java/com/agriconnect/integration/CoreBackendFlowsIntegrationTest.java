package com.agriconnect.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.seed-demo-data=false",
        "app.jwt.secret=integration-test-secret-key-at-least-32-characters"
})
@AutoConfigureMockMvc
class CoreBackendFlowsIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void registerAndLoginReturnJwt() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String email = "farmer-" + suffix + "@example.com";
        String register = """
                {"name":"Test Farmer","email":"%s","password":"Demo@123","mobile":"98765%d","role":"FARMER","district":"Indore","village":"Test","preferredLanguage":"Hindi"}
                """.formatted(email, Math.abs(UUID.randomUUID().hashCode()) % 100000);

        MvcResult registered = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated()).andReturn();
        JsonNode registerBody = objectMapper.readTree(registered.getResponse().getContentAsString());
        assertThat(registerBody.get("token").asText()).isNotBlank();

        String login = objectMapper.createObjectNode()
                .put("email", email).put("password", "Demo@123").toString();
        MvcResult loggedIn = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(loggedIn.getResponse().getContentAsString()).get("token").asText()).isNotBlank();
    }

    @Test
    void farmerListingMatchesBuyerRequirement() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerEmail = "listing-farmer-" + suffix + "@example.com";
        String buyerEmail = "listing-buyer-" + suffix + "@example.com";
        String farmerToken = registerAndLogin(farmerEmail, "FARMER");
        String buyerToken = registerAndLogin(buyerEmail, "BUYER");

        MvcResult listingResult = mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"Soybean","quantityQuintals":40,"expectedPricePerQuintal":4600,"qualityNotes":"Clean","moisturePercent":10.5,"district":"Indore","village":"Test","availableFrom":"2026-12-29","status":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult requirementResult = mvc.perform(post("/api/requirements")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"Soybean","requiredQuantityQuintals":35,"targetPricePerQuintal":4550,"qualityNotes":"FAQ","maxMoisturePercent":12,"deliveryDistrict":"Indore","requiredBy":"2027-01-15","status":"OPEN"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long requirementId = objectMapper.readTree(requirementResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult matchResult = mvc.perform(get("/api/matches")
                        .param("listingId", String.valueOf(listingId))
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode matches = objectMapper.readTree(matchResult.getResponse().getContentAsString());
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).get("score").asInt()).isEqualTo(100);
        assertThat(matches.get(0).get("reasons").toString()).contains("Same crop");
        assertThat(requirementId).isPositive();
    }

    @Test
    void listingAndDealArePrivateToOwnersAndParticipants() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("privacy-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("privacy-buyer-" + suffix + "@example.com", "BUYER");
        String transportToken = registerAndLogin("privacy-transport-" + suffix + "@example.com", "TRANSPORT_PROVIDER");

        JsonNode farmer = me(farmerToken);
        JsonNode buyer = me(buyerToken);

        MvcResult listingResult = mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"Wheat","quantityQuintals":20,"district":"Indore","status":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/listings/" + listingId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"Tampered","quantityQuintals":21,"district":"Indore","status":"AVAILABLE"}
                                """))
                .andExpect(status().isForbidden());

        String deal = """
                {"farmerId":%d,"buyerId":%d,"cropName":"Wheat","quantityQuintals":20,"agreedPricePerQuintal":2400,"deliveryLocation":"Indore"}
                """.formatted(farmer.get("id").asLong(), buyer.get("id").asLong());
        MvcResult dealResult = mvc.perform(post("/api/deals")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(deal))
                .andExpect(status().isCreated()).andReturn();
        long dealId = objectMapper.readTree(dealResult.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/deals/" + dealId + "/payments")
                        .header("Authorization", "Bearer " + transportToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void marketplaceFiltersAndMineRoutesAreScopedToTheAuthenticatedRole() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("market-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("market-buyer-" + suffix + "@example.com", "BUYER");

        mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"FilterSoybean","quantityQuintals":42,"expectedPricePerQuintal":4700,"district":"Indore","village":"Test","status":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated());

        MvcResult filtered = mvc.perform(get("/api/listings")
                        .param("crop", "FilterSoybean")
                        .param("minPrice", "4600")
                        .param("maxPrice", "4800")
                        .param("minQuantity", "40")
                        .param("maxQuantity", "45"))
                .andExpect(status().isOk()).andReturn();
        JsonNode listingPage = objectMapper.readTree(filtered.getResponse().getContentAsString());
        assertThat(listingPage.get("content")).hasSize(1);
        assertThat(listingPage.get("content").get(0).get("cropName").asText()).isEqualTo("FilterSoybean");

        MvcResult mine = mvc.perform(get("/api/listings/mine")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(mine.getResponse().getContentAsString()).get("content")).hasSize(1);

        mvc.perform(get("/api/listings/mine")).andExpect(status().isForbidden());
        mvc.perform(get("/api/listings/mine").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/requirements")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"FilterSoybean","requiredQuantityQuintals":30,"deliveryDistrict":"Indore","status":"OPEN"}
                                """))
                .andExpect(status().isCreated());
        MvcResult myRequirements = mvc.perform(get("/api/requirements/mine")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(myRequirements.getResponse().getContentAsString()).get("content")).hasSize(1);
    }

    private String registerAndLogin(String email, String role) throws Exception {
        String mobile = "98765" + String.format("%05d", Math.abs(email.hashCode()) % 100000);
        String register = """
                {"name":"Flow User","email":"%s","password":"Demo@123","mobile":"%s","role":"%s","district":"Indore","village":"Test","preferredLanguage":"Hindi"}
                """.formatted(email, mobile, role);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated());
        String login = objectMapper.createObjectNode().put("email", email).put("password", "Demo@123").toString();
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode me(String token) throws Exception {
        MvcResult result = mvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
