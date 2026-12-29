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

    @Test
    void matchingAndPrivateOfferCounterFlowIsParticipantOnlyAndDoesNotCreateDeal() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("match-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("match-buyer-" + suffix + "@example.com", "BUYER");
        String outsiderToken = registerAndLogin("match-outsider-" + suffix + "@example.com", "BUYER");
        long farmerId = me(farmerToken).get("id").asLong();
        long buyerId = me(buyerToken).get("id").asLong();

        MvcResult listingResult = mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"MatchSoybean","quantityQuintals":30,"expectedPricePerQuintal":4700,"district":"Indore","status":"AVAILABLE"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult requirementResult = mvc.perform(post("/api/requirements")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"MatchSoybean","requiredQuantityQuintals":25,"targetPricePerQuintal":4600,"deliveryDistrict":"Indore","status":"OPEN"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long requirementId = objectMapper.readTree(requirementResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult listingMatches = mvc.perform(get("/api/matches")
                        .param("listingId", String.valueOf(listingId))
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode listingMatchList = objectMapper.readTree(listingMatches.getResponse().getContentAsString());
        assertThat(listingMatchList).hasSize(1);
        assertThat(listingMatchList.get(0).get("requirementId").asLong()).isEqualTo(requirementId);
        assertThat(listingMatchList.get(0).get("score").asInt()).isPositive();

        MvcResult requirementMatches = mvc.perform(get("/api/matches")
                        .param("requirementId", String.valueOf(requirementId))
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(requirementMatches.getResponse().getContentAsString())
                .get(0).get("listingId").asLong()).isEqualTo(listingId);

        String buyerOffer = objectMapper.createObjectNode()
                .put("toUserId", farmerId).put("listingId", listingId).put("cropName", "MatchSoybean")
                .put("quantityQuintals", 20).put("pricePerQuintal", 4500)
                .put("message", "Private offer").toString();
        MvcResult offerResult = mvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(buyerOffer))
                .andExpect(status().isCreated()).andReturn();
        JsonNode offer = objectMapper.readTree(offerResult.getResponse().getContentAsString());
        long offerId = offer.get("id").asLong();
        assertThat(offer.get("listingId").asLong()).isEqualTo(listingId);
        assertThat(offer.get("status").asText()).isEqualTo("PENDING");

        MvcResult farmerInbox = mvc.perform(get("/api/offers/mine")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(farmerInbox.getResponse().getContentAsString())).hasSize(1);
        MvcResult outsiderInbox = mvc.perform(get("/api/offers/mine")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(outsiderInbox.getResponse().getContentAsString())).isEmpty();
        mvc.perform(post("/api/offers/" + offerId + "/accept")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        String counter = objectMapper.createObjectNode()
                .put("pricePerQuintal", 4650).put("quantityQuintals", 18)
                .put("message", "Private counter").toString();
        MvcResult counterResult = mvc.perform(post("/api/offers/" + offerId + "/counter")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(counter))
                .andExpect(status().isOk()).andReturn();
        JsonNode counterOffer = objectMapper.readTree(counterResult.getResponse().getContentAsString());
        long counterId = counterOffer.get("id").asLong();
        assertThat(counterOffer.get("listingId").asLong()).isEqualTo(listingId);
        assertThat(counterOffer.get("toUserId").asLong()).isEqualTo(buyerId);

        MvcResult buyerInbox = mvc.perform(get("/api/offers/mine")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode buyerOffers = objectMapper.readTree(buyerInbox.getResponse().getContentAsString());
        assertThat(buyerOffers).hasSize(2);
        assertThat(buyerOffers.toString()).contains("COUNTERED", "PENDING");

        mvc.perform(post("/api/offers/" + counterId + "/accept")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
        MvcResult acceptedResult = mvc.perform(post("/api/offers/" + counterId + "/accept")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(acceptedResult.getResponse().getContentAsString())
                .get("status").asText()).isEqualTo("ACCEPTED");
        MvcResult buyerDeals = mvc.perform(get("/api/deals/mine")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(buyerDeals.getResponse().getContentAsString())).isEmpty();

        String requirementOffer = objectMapper.createObjectNode()
                .put("toUserId", buyerId).put("requirementId", requirementId)
                .put("cropName", "MatchSoybean").put("quantityQuintals", 15)
                .put("pricePerQuintal", 4550).toString();
        MvcResult requirementOfferResult = mvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(requirementOffer))
                .andExpect(status().isCreated()).andReturn();
        assertThat(objectMapper.readTree(requirementOfferResult.getResponse().getContentAsString())
                .get("requirementId").asLong()).isEqualTo(requirementId);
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
