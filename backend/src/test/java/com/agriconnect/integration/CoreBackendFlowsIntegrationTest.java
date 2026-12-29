package com.agriconnect.integration;

import com.agriconnect.entity.Role;
import com.agriconnect.entity.User;
import com.agriconnect.entity.ContactVisibility;
import com.agriconnect.repository.UserRepository;
import com.agriconnect.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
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
    @Autowired UserRepository users;
    @Autowired JwtService jwtService;

    @Test
    void registerAndLoginReturnJwt() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String email = "farmer-" + suffix + "@example.com";
        String register = """
                {"name":"Test Farmer","email":"%s","password":"Demo@123","mobile":"98765%s","role":"FARMER","district":"Indore","village":"Test","preferredLanguage":"Hindi"}
                """.formatted(email, String.format("%05d", Math.floorMod(UUID.randomUUID().hashCode(), 100000)));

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
    void transportProviderVehicleIsVisibleToFarmersAndBuyersWithoutExposingHiddenContact() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String providerEmail = "transport-provider-" + suffix + "@example.com";
        String providerToken = registerAndLogin(providerEmail, "TRANSPORT_PROVIDER");
        String farmerToken = registerAndLogin("transport-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("transport-buyer-" + suffix + "@example.com", "BUYER");
        String request = objectMapper.createObjectNode()
                .put("vehicleType", "Test Pickup")
                .put("registrationNumber", "TEST-" + suffix.substring(0, 8))
                .put("loadCapacityQuintals", 12)
                .put("serviceAreas", "Indore, Ujjain")
                .put("indicativeRatePerKm", 45)
                .toString();

        JsonNode created = objectMapper.readTree(mvc.perform(post("/api/transport/vehicles")
                        .header("Authorization", "Bearer " + providerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(created.get("contactSharing").asBoolean()).isTrue();
        assertThat(created.has("providerMobile")).isFalse();

        for (String token : List.of(farmerToken, buyerToken)) {
            JsonNode directory = objectMapper.readTree(mvc.perform(get("/api/transport/vehicles")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            assertThat(directory.findValuesAsText("vehicleType")).contains("Test Pickup");
        }

        User provider = users.findByEmailIgnoreCase(providerEmail).orElseThrow();
        provider.setContactVisibility(ContactVisibility.HIDDEN);
        users.saveAndFlush(provider);
        JsonNode hiddenDirectory = objectMapper.readTree(mvc.perform(get("/api/transport/vehicles")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode hiddenVehicle = null;
        for (JsonNode vehicle : hiddenDirectory) {
            if (vehicle.get("id").asLong() == created.get("id").asLong()) {
                hiddenVehicle = vehicle;
                break;
            }
        }
        assertThat(hiddenVehicle).isNotNull();
        assertThat(hiddenVehicle.get("contactSharing").asBoolean()).isFalse();
        assertThat(hiddenVehicle.has("providerMobile")).isFalse();

        mvc.perform(post("/api/transport/vehicles")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isForbidden());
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
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode matches = objectMapper.readTree(matchResult.getResponse().getContentAsString());
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).get("score").asInt()).isEqualTo(100);
        assertThat(matches.get(0).get("reasons").toString()).contains("Same crop");
        assertThat(requirementId).isPositive();
        mvc.perform(get("/api/matches").param("listingId", String.valueOf(listingId))
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/matches").param("requirementId", String.valueOf(requirementId))
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/matches").param("requirementId", String.valueOf(requirementId))
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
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

    @Test
    void dealNeedsBothConfirmationsAndEnforcesStatusAndPaymentLifecycle() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("deal-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("deal-buyer-" + suffix + "@example.com", "BUYER");
        String outsiderToken = registerAndLogin("deal-outsider-" + suffix + "@example.com", "BUYER");
        long farmerId = me(farmerToken).get("id").asLong();
        long buyerId = me(buyerToken).get("id").asLong();

        String request = objectMapper.createObjectNode()
                .put("farmerId", farmerId).put("buyerId", buyerId).put("cropName", "LifecycleSoybean")
                .put("quantityQuintals", 10).put("agreedPricePerQuintal", 1000)
                .put("qualityNotes", "FAQ").put("moisturePercent", 10.5)
                .put("deliveryLocation", "Indore").put("expectedDeliveryDate", "2027-01-20")
                .put("paymentDueDate", "2027-02-20").put("paymentTerms", "Pay in two installments")
                .toString();
        MvcResult created = mvc.perform(post("/api/deals")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated()).andReturn();
        JsonNode draft = objectMapper.readTree(created.getResponse().getContentAsString());
        long dealId = draft.get("id").asLong();
        assertThat(draft.get("status").asText()).isEqualTo("DRAFT");
        assertThat(draft.get("farmerConfirmed").asBoolean()).isFalse();
        assertThat(draft.get("buyerConfirmed").asBoolean()).isFalse();
        assertThat(draft.get("qualityNotes").asText()).isEqualTo("FAQ");
        assertThat(draft.get("paymentTerms").asText()).isEqualTo("Pay in two installments");

        mvc.perform(patch("/api/deals/" + dealId + "/status")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/deals/" + dealId + "/status")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"AGREED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/deals/" + dealId + "/payments")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1000,\"paymentDate\":\"2026-12-29\",\"method\":\"Cash\"}"))
                .andExpect(status().isBadRequest());

        MvcResult buyerConfirmation = mvc.perform(post("/api/deals/" + dealId + "/confirm")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode awaitingFarmer = objectMapper.readTree(buyerConfirmation.getResponse().getContentAsString());
        assertThat(awaitingFarmer.get("status").asText()).isEqualTo("DRAFT");
        assertThat(awaitingFarmer.get("buyerConfirmed").asBoolean()).isTrue();
        assertThat(awaitingFarmer.get("farmerConfirmed").asBoolean()).isFalse();

        MvcResult farmerConfirmation = mvc.perform(post("/api/deals/" + dealId + "/confirm")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode agreed = objectMapper.readTree(farmerConfirmation.getResponse().getContentAsString());
        assertThat(agreed.get("status").asText()).isEqualTo("AGREED");
        assertThat(agreed.get("farmerConfirmed").asBoolean()).isTrue();
        assertThat(agreed.get("buyerConfirmed").asBoolean()).isTrue();

        mvc.perform(patch("/api/deals/" + dealId + "/status")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        MvcResult partialPayment = mvc.perform(post("/api/deals/" + dealId + "/payments")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":4000,\"paymentDate\":\"2026-12-29\",\"method\":\"Cash\",\"note\":\"First installment\"}"))
                .andExpect(status().isCreated()).andReturn();
        assertThat(objectMapper.readTree(partialPayment.getResponse().getContentAsString()).get("amount").asInt())
                .isEqualTo(4000);
        JsonNode withPartialPayment = objectMapper.readTree(mvc.perform(get("/api/deals/" + dealId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(withPartialPayment.get("paymentStatus").asText()).isEqualTo("PARTIALLY_PAID");

        mvc.perform(post("/api/deals/" + dealId + "/payments")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":6000,\"paymentDate\":\"2027-01-01\",\"method\":\"Bank transfer\"}"))
                .andExpect(status().isCreated());
        JsonNode fullyPaid = objectMapper.readTree(mvc.perform(get("/api/deals/" + dealId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(fullyPaid.get("paymentStatus").asText()).isEqualTo("PAID");

        mvc.perform(patch("/api/deals/" + dealId + "/status")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DRAFT\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/deals/" + dealId).header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/deals/" + dealId + "/payments").header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void acceptedOfferCanCreateOnlyOneDraftDeal() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("offer-deal-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("offer-deal-buyer-" + suffix + "@example.com", "BUYER");
        long farmerId = me(farmerToken).get("id").asLong();

        MvcResult listingResult = mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cropName\":\"OfferDealSoybean\",\"quantityQuintals\":20,\"district\":\"Indore\",\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isCreated()).andReturn();
        long listingId = objectMapper.readTree(listingResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult offerResult = mvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode().put("toUserId", farmerId).put("listingId", listingId)
                                .put("cropName", "OfferDealSoybean").put("quantityQuintals", 12)
                                .put("pricePerQuintal", 4200).toString()))
                .andExpect(status().isCreated()).andReturn();
        long offerId = objectMapper.readTree(offerResult.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/offers/" + offerId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        String terms = """
                {"qualityNotes":"FAQ","moisturePercent":10.5,"deliveryLocation":"Indore","expectedDeliveryDate":"2027-01-20","paymentDueDate":"2027-02-20","paymentTerms":"Due after delivery"}
                """;
        MvcResult dealResult = mvc.perform(post("/api/deals/from-offer/" + offerId)
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(terms))
                .andExpect(status().isCreated()).andReturn();
        JsonNode deal = objectMapper.readTree(dealResult.getResponse().getContentAsString());
        assertThat(deal.get("status").asText()).isEqualTo("DRAFT");
        assertThat(deal.get("acceptedOfferId").asLong()).isEqualTo(offerId);
        assertThat(deal.get("quantityQuintals").asInt()).isEqualTo(12);
        assertThat(deal.get("agreedPricePerQuintal").asInt()).isEqualTo(4200);

        mvc.perform(post("/api/deals/from-offer/" + offerId)
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(terms))
                .andExpect(status().isBadRequest());
    }

    @Test
    void connectionAndHistoryEndpointsReturnOnlyTheCurrentUsersData() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("history-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("history-buyer-" + suffix + "@example.com", "BUYER");
        String outsiderToken = registerAndLogin("history-outsider-" + suffix + "@example.com", "BUYER");
        long farmerId = me(farmerToken).get("id").asLong();
        long buyerId = me(buyerToken).get("id").asLong();

        mvc.perform(post("/api/listings")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cropName\":\"HistorySoybean\",\"quantityQuintals\":15,\"district\":\"Indore\",\"status\":\"AVAILABLE\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/requirements")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cropName\":\"HistorySoybean\",\"requiredQuantityQuintals\":10,\"deliveryDistrict\":\"Indore\",\"status\":\"OPEN\"}"))
                .andExpect(status().isCreated());

        String dealRequest = objectMapper.createObjectNode().put("farmerId", farmerId).put("buyerId", buyerId)
                .put("cropName", "HistorySoybean").put("quantityQuintals", 10)
                .put("agreedPricePerQuintal", 4000).put("deliveryLocation", "Indore").toString();
        MvcResult dealResult = mvc.perform(post("/api/deals")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(dealRequest))
                .andExpect(status().isCreated()).andReturn();
        long dealId = objectMapper.readTree(dealResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult connectionResult = mvc.perform(post("/api/connections")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode().put("connectionUserId", buyerId).put("note", "Buyer").toString()))
                .andExpect(status().isCreated()).andReturn();
        long connectionId = objectMapper.readTree(connectionResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult connectionDeals = mvc.perform(get("/api/connections/" + connectionId + "/deals")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(connectionDeals.getResponse().getContentAsString()).get(0).get("id").asLong())
                .isEqualTo(dealId);
        mvc.perform(get("/api/connections/" + connectionId + "/deals")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        JsonNode farmerHistory = objectMapper.readTree(mvc.perform(get("/api/history/mine")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(farmerHistory.get("listings")).hasSize(1);
        assertThat(farmerHistory.get("requirements")).isEmpty();
        assertThat(farmerHistory.get("deals")).hasSize(1);
        assertThat(farmerHistory.get("deals").get(0).get("paymentStatus").asText()).isEqualTo("PENDING");

        JsonNode buyerHistory = objectMapper.readTree(mvc.perform(get("/api/history/mine")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(buyerHistory.get("listings")).isEmpty();
        assertThat(buyerHistory.get("requirements")).hasSize(1);
        assertThat(buyerHistory.get("deals")).hasSize(1);
        assertThat(buyerHistory.get("deals").get(0).get("id").asLong()).isEqualTo(dealId);
        JsonNode buyerConnections = objectMapper.readTree(mvc.perform(get("/api/connections/mine")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(buyerConnections).isEmpty();

        JsonNode outsiderHistory = objectMapper.readTree(mvc.perform(get("/api/history/mine")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(outsiderHistory.get("listings")).isEmpty();
        assertThat(outsiderHistory.get("requirements")).isEmpty();
        assertThat(outsiderHistory.get("deals")).isEmpty();
        assertThat(outsiderHistory.get("offers")).isEmpty();

        mvc.perform(delete("/api/connections/" + connectionId).header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/connections/" + connectionId).header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void profileUpdateIsSelfOnlyAndCannotChangeEmailOrRole() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("profile-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("profile-buyer-" + suffix + "@example.com", "BUYER");
        String transportToken = registerAndLogin("profile-transport-" + suffix + "@example.com", "TRANSPORT_PROVIDER");
        JsonNode originalFarmer = me(farmerToken);
        JsonNode originalBuyer = me(buyerToken);

        JsonNode updatedFarmer = objectMapper.readTree(mvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("name", "Profile Updated Farmer")
                                .put("mobile", "9876543214")
                                .put("village", "New Village")
                                .put("district", "Dewas")
                                .put("state", "Madhya Pradesh")
                                .put("preferredLanguage", "Hindi")
                                .put("contactSharing", false)
                                .put("role", "ADMIN")
                                .put("email", "changed@example.com").toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(updatedFarmer.get("name").asText()).isEqualTo("Profile Updated Farmer");
        assertThat(updatedFarmer.get("mobile").asText()).isEqualTo("9876543214");
        assertThat(updatedFarmer.get("state").asText()).isEqualTo("Madhya Pradesh");
        assertThat(updatedFarmer.get("contactSharing").asBoolean()).isFalse();
        assertThat(updatedFarmer.get("contactVisibility").asText()).isEqualTo("HIDDEN");
        assertThat(updatedFarmer.get("role").asText()).isEqualTo("FARMER");
        assertThat(updatedFarmer.get("email").asText()).isEqualTo(originalFarmer.get("email").asText());
        assertThat(updatedFarmer.get("phoneVerified").asBoolean()).isFalse();
        mvc.perform(get("/api/users/" + originalFarmer.get("id").asLong())
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/users/" + originalFarmer.get("id").asLong())
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Attempted edit\",\"district\":\"Dewas\"}"))
                .andExpect(status().isNotFound());
        JsonNode farmerAfterOtherRequest = objectMapper.readTree(mvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(farmerAfterOtherRequest.get("name").asText()).isEqualTo("Profile Updated Farmer");

        JsonNode updatedBuyer = objectMapper.readTree(mvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("name", "Profile Updated Buyer")
                                .put("mobile", "9876543215")
                                .put("district", "Indore")
                                .put("state", "Madhya Pradesh")
                                .put("preferredLanguage", "English")
                                .put("contactSharing", true)
                                .put("businessName", "Buyer Business")
                                .put("businessLocation", "Indore Market")
                                .put("cropsPurchased", "Soybean, Wheat").toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(updatedBuyer.get("role").asText()).isEqualTo("BUYER");
        assertThat(updatedBuyer.get("businessName").asText()).isEqualTo("Buyer Business");
        assertThat(updatedBuyer.get("businessLocation").asText()).isEqualTo("Indore Market");
        assertThat(updatedBuyer.get("cropsPurchased").asText()).isEqualTo("Soybean, Wheat");
        assertThat(updatedBuyer.get("contactSharing").asBoolean()).isTrue();
        assertThat(updatedBuyer.get("email").asText()).isEqualTo(originalBuyer.get("email").asText());

        JsonNode updatedTransport = objectMapper.readTree(mvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + transportToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode()
                                .put("name", "Profile Updated Provider")
                                .put("mobile", "9876543216")
                                .put("district", "Ujjain")
                                .put("state", "Madhya Pradesh")
                                .put("preferredLanguage", "Hindi")
                                .put("contactSharing", true)
                                .put("serviceAreas", "Ujjain, Indore")
                                .put("vehicleTypes", "Pickup, Mini Truck").toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(updatedTransport.get("serviceAreas").asText()).isEqualTo("Ujjain, Indore");
        assertThat(updatedTransport.get("vehicleTypes").asText()).isEqualTo("Pickup, Mini Truck");
    }

    @Test
    void passwordChangeVerifiesCurrentPasswordAndFarmApiIsFarmerOnly() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("password-farmer-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("password-buyer-" + suffix + "@example.com", "BUYER");

        mvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"incorrect\",\"newPassword\":\"NewPassword@123\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Demo@123\",\"newPassword\":\"NewPassword@123\"}"))
                .andExpect(status().isNoContent());
        String farmerEmail = me(farmerToken).get("email").asText();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode().put("email", farmerEmail)
                                .put("password", "Demo@123").toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.createObjectNode().put("email", farmerEmail)
                                .put("password", "NewPassword@123").toString()))
                .andExpect(status().isOk());

        MvcResult season = mvc.perform(post("/api/farm/crop-seasons")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"ProfileGuardCrop","seasonLabel":"Kharif","seasonYear":2026,"sowingDate":"2026-06-15","landSize":2,"landUnit":"ACRE"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long seasonId = objectMapper.readTree(season.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/farm/crop-seasons/mine").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/summary")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void farmRecordsArePrivateAndSalesExpensesProduceOnlyCompleteProfit() throws Exception {
        String suffix = UUID.randomUUID().toString();
        String farmerToken = registerAndLogin("farm-owner-" + suffix + "@example.com", "FARMER");
        String otherFarmerToken = registerAndLogin("farm-other-" + suffix + "@example.com", "FARMER");
        String buyerToken = registerAndLogin("farm-buyer-" + suffix + "@example.com", "BUYER");
        String transportToken = registerAndLogin("farm-transport-" + suffix + "@example.com", "TRANSPORT_PROVIDER");
        String adminToken = createAdminToken("farm-admin-" + suffix + "@example.com");

        MvcResult seasonResult = mvc.perform(post("/api/farm/crop-seasons")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cropName":"FarmPrivacySoy","seasonLabel":"Kharif","seasonYear":2026,"sowingDate":"2026-06-15","landSize":5.5,"landUnit":"ACRE","estimatedRevenue":60000}
                                """))
                .andExpect(status().isCreated()).andReturn();
        JsonNode season = objectMapper.readTree(seasonResult.getResponse().getContentAsString());
        long seasonId = season.get("id").asLong();
        assertThat(season.get("landUnit").asText()).isEqualTo("ACRE");
        assertThat(objectMapper.readTree(mvc.perform(get("/api/farm/crop-seasons/" + seasonId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("sowingDate").asText()).isEqualTo("2026-06-15");

        JsonNode otherFarmerSeasons = objectMapper.readTree(mvc.perform(get("/api/farm/crop-seasons/mine")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(otherFarmerSeasons).isEmpty();
        mvc.perform(get("/api/farm/crop-seasons/" + seasonId)
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        for (String token : List.of(buyerToken, transportToken, adminToken)) {
            mvc.perform(get("/api/farm/crop-seasons/mine").header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/farm/crop-seasons/" + seasonId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/summary")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }

        MvcResult expenseResult = mvc.perform(post("/api/farm/crop-seasons/" + seasonId + "/expenses")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"category":"SEEDS","amount":1000,"expenseDate":"2026-06-20","note":"Soybean seed"}
                                """))
                .andExpect(status().isCreated()).andReturn();
        long expenseId = objectMapper.readTree(expenseResult.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/farm/crop-seasons/" + seasonId + "/expenses/" + expenseId)
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"category":"SEEDS","amount":1500,"expenseDate":"2026-06-20","note":"Updated seed cost"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(put("/api/farm/crop-seasons/" + seasonId + "/expenses/" + expenseId)
                        .header("Authorization", "Bearer " + otherFarmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"category":"SEEDS","amount":1,"expenseDate":"2026-06-20","note":"Not owner"}
                                """))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/expenses")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/farm/crop-seasons/" + seasonId + "/sales")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantitySoldQuintals":10,"pricePerQuintal":5000,"saleDate":"2026-12-10","buyerNote":"Local purchaser"}
                                """))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/farm/crop-seasons/" + seasonId + "/fertilizers")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fertilizerName":"Urea","quantity":"20 kg","cost":800,"applicationDate":"2026-07-01","observation":"Applied before rain"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/farm/crop-seasons/" + seasonId + "/treatments")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diseaseOrPest":"Leaf spot","treatmentName":"Neem treatment","quantity":"2 L","applicationDate":"2026-07-05","observation":"Small affected area"}
                                """))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/treatments")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        JsonNode summary = objectMapper.readTree(mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/summary")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(summary.get("totalExpenses").decimalValue()).isEqualByComparingTo("1500");
        assertThat(summary.get("actualRevenue").decimalValue()).isEqualByComparingTo("50000");
        assertThat(summary.get("netResult").decimalValue()).isEqualByComparingTo("48500");
        assertThat(summary.get("complete").asBoolean()).isTrue();

        JsonNode overall = objectMapper.readTree(mvc.perform(get("/api/farm/summary")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(overall.get("netResult").decimalValue()).isEqualByComparingTo("48500");
        assertThat(overall.get("complete").asBoolean()).isTrue();
        mvc.perform(post("/api/farm/voice-expense/parse")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"transcript\":\"2000 rupees fertilizer\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/farm/crop-seasons/" + seasonId + "/expenses/" + expenseId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isNoContent());
        JsonNode incomplete = objectMapper.readTree(mvc.perform(get("/api/farm/crop-seasons/" + seasonId + "/summary")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(incomplete.get("complete").asBoolean()).isFalse();
        assertThat(incomplete.get("netResult").isNull()).isTrue();
    }

    private String createAdminToken(String email) {
        User admin = new User();
        admin.setName("Farm API admin");
        admin.setEmail(email);
        admin.setPasswordHash("test-only");
        admin.setMobile("9876500000");
        admin.setDistrict("Indore");
        admin.setRole(Role.ADMIN);
        users.save(admin);
        return jwtService.generateToken(email, Role.ADMIN.name());
    }

    private String registerAndLogin(String email, String role) throws Exception {
        String mobile = "98765" + String.format("%05d", Math.floorMod(email.hashCode(), 100000));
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
