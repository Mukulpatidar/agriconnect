package com.agriconnect.service;

import com.agriconnect.dto.Dtos.MandiPriceResponse;
import com.agriconnect.dto.Dtos.MandiRefreshResponse;
import com.agriconnect.entity.Crop;
import com.agriconnect.entity.MandiPrice;
import com.agriconnect.repository.CropRepository;
import com.agriconnect.repository.MandiPriceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AgmarknetMandiPriceProviderTest {

    private final List<MandiPrice> db = new ArrayList<>();
    private final ObjectMapper mapper = new ObjectMapper();
    private MandiPriceRepository repo;
    private CropRepository crops;
    private SampleMandiPriceProvider sampleFallback;
    private HttpClient httpClient;

    @BeforeEach
    void setup() {
        db.clear();
        repo = mock(MandiPriceRepository.class);
        when(repo.save(any(MandiPrice.class))).thenAnswer(inv -> {
            MandiPrice m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId((long) (db.size() + 1));
                db.add(m);
            }
            return m;
        });
        when(repo.findByMandiNameAndCropNameAndVarietyAndPriceDate(anyString(), anyString(), anyString(), any(LocalDate.class)))
                .thenAnswer(inv -> {
                    String mandi = inv.getArgument(0);
                    String crop = inv.getArgument(1);
                    String variety = inv.getArgument(2);
                    LocalDate date = inv.getArgument(3);
                    return db.stream()
                            .filter(m -> m.getMandiName().equals(mandi)
                                    && m.getCropName().equals(crop)
                                    && m.getVariety().equals(variety)
                                    && m.getPriceDate().equals(date))
                            .findFirst();
                });
        when(repo.existsBySampleFalse()).thenAnswer(inv -> db.stream().anyMatch(m -> !m.isSample()));
        when(repo.findBySampleFalse()).thenAnswer(inv -> db.stream().filter(m -> !m.isSample()).toList());
        org.mockito.Mockito.doAnswer(inv -> {
            Iterable<MandiPrice> toDelete = inv.getArgument(0);
            for (MandiPrice m : toDelete) db.remove(m);
            return null;
        }).when(repo).deleteAllInBatch(any(Iterable.class));
        when(repo.findBySampleAndCropNameContainingIgnoreCaseAndStateContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndMandiNameContainingIgnoreCaseOrderByPriceDateDescMandiNameAsc(
                anyBoolean(), anyString(), anyString(), anyString(), anyString()))
                .thenAnswer(inv -> {
                    boolean sample = inv.getArgument(0);
                    String crop = ((String) inv.getArgument(1)).toLowerCase();
                    String state = ((String) inv.getArgument(2)).toLowerCase();
                    String district = ((String) inv.getArgument(3)).toLowerCase();
                    String mandi = ((String) inv.getArgument(4)).toLowerCase();
                    return db.stream()
                            .filter(m -> m.isSample() == sample
                                    && m.getCropName().toLowerCase().contains(crop)
                                    && m.getState().toLowerCase().contains(state)
                                    && m.getDistrict().toLowerCase().contains(district)
                                    && m.getMandiName().toLowerCase().contains(mandi))
                            .sorted((a, b) -> b.getPriceDate().compareTo(a.getPriceDate()))
                            .toList();
                });

        crops = mock(CropRepository.class);
        Crop soybean = new Crop();
        soybean.setName("Soybean");
        Crop wheat = new Crop();
        wheat.setName("Wheat");
        when(crops.findAll()).thenReturn(List.of(soybean, wheat));

        sampleFallback = new SampleMandiPriceProvider(repo);
        httpClient = mock(HttpClient.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void mapsFieldsAndUpsertsWithoutDuplicatesAndNeverMixesSample() throws Exception {
        // Seed one sample row
        MandiPrice sample = new MandiPrice();
        sample.setId(99L);
        sample.setCropName("Wheat");
        sample.setMandiName("Demo Mandi");
        sample.setDistrict("Indore");
        sample.setState("Madhya Pradesh");
        sample.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        sample.setModalPricePerQuintal(new BigDecimal("2400"));
        sample.setSource(SampleMandiPriceProvider.SAMPLE_SOURCE);
        sample.setSample(true);
        db.add(sample);

        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String page1 = """
                {
                  "records": [
                    {
                      "state": "Madhya Pradesh",
                      "district": "Indore",
                      "market": "Indore APMC",
                      "commodity": "Soyabean",
                      "variety": "Yellow",
                      "grade": "FAQ",
                      "arrival_date": "%s",
                      "min_price": "4300",
                      "max_price": "4700",
                      "modal_price": "4550"
                    }
                  ]
                }
                """.formatted(todayDmy);
        String page1Updated = page1.replace("4550", "4600");

        HttpResponse<String> r1 = mock(HttpResponse.class);
        when(r1.statusCode()).thenReturn(200);
        when(r1.body()).thenReturn(page1);
        HttpResponse<String> r2 = mock(HttpResponse.class);
        when(r2.statusCode()).thenReturn(200);
        when(r2.body()).thenReturn(page1Updated);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(r1, r2);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "FAKE_TEST_KEY", "https://example.test/mandi", 100, 1, 5, 0, "");

        MandiRefreshResponse first = provider.refresh("Madhya Pradesh", null, null);
        assertThat(first.success()).isTrue();
        assertThat(first.fetchedCount()).isEqualTo(1);
        assertThat(first.source()).isEqualTo(AgmarknetMandiPriceProvider.AGMARKNET_SOURCE);

        // Re-refresh updates same record (no duplicate!)
        MandiRefreshResponse second = provider.refresh("Madhya Pradesh", null, null);
        assertThat(second.success()).isTrue();
        long liveCount = db.stream().filter(m -> !m.isSample()).count();
        assertThat(liveCount).isEqualTo(1);

        // prices() returns ONLY live rows (never mixes sample row!)
        List<MandiPriceResponse> results = provider.prices(null, null, null, null);
        assertThat(results).hasSize(1);
        MandiPriceResponse row = results.get(0);
        assertThat(row.cropName()).isEqualTo("Soybean");
        assertThat(row.commodityName()).isEqualTo("Soyabean");
        assertThat(row.variety()).isEqualTo("Yellow");
        assertThat(row.grade()).isEqualTo("FAQ");
        assertThat(row.modalPricePerQuintal()).isEqualByComparingTo("4600");
        assertThat(row.sample()).isFalse();
        assertThat(row.stale()).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void apiFailureKeepsOldDataAndRedactsKey() throws Exception {
        MandiPrice existing = new MandiPrice();
        existing.setId(1L);
        existing.setCropName("Wheat");
        existing.setMandiName("Indore APMC");
        existing.setDistrict("Indore");
        existing.setState("Madhya Pradesh");
        existing.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(2));
        existing.setModalPricePerQuintal(new BigDecimal("2420"));
        existing.setSource(AgmarknetMandiPriceProvider.AGMARKNET_SOURCE);
        existing.setSample(false);
        db.add(existing);

        HttpResponse<String> fail = mock(HttpResponse.class);
        when(fail.statusCode()).thenReturn(503);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(fail);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "SUPER_SECRET_TEST_KEY", "https://example.test/mandi", 100, 1, 5, 0, "");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isFalse();
        assertThat(res.message()).contains("503").doesNotContain("SUPER_SECRET_TEST_KEY");

        // Old data kept intact and flagged as stale (2 days old)
        List<MandiPriceResponse> results = provider.prices(null, null, null, null);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).modalPricePerQuintal()).isEqualByComparingTo("2420");
        assertThat(results.get(0).stale()).isTrue();
    }

    @Test
    void noApiKeyFallsBackToLabelledSampleRows() {
        MandiPrice sample = new MandiPrice();
        sample.setId(1L);
        sample.setCropName("Wheat");
        sample.setMandiName("Indore Mandi");
        sample.setDistrict("Indore");
        sample.setState("Madhya Pradesh");
        sample.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        sample.setModalPricePerQuintal(new BigDecimal("2420"));
        sample.setSource(SampleMandiPriceProvider.SAMPLE_SOURCE);
        sample.setSample(true);
        db.add(sample);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "", "https://example.test/mandi", 100, 1, 5, 0, "");

        assertThat(provider.isConfigured()).isFalse();
        MandiRefreshResponse refresh = provider.refresh(null, null, null);
        assertThat(refresh.usedFallback()).isTrue();
        assertThat(refresh.success()).isFalse();

        List<MandiPriceResponse> rows = provider.prices("Wheat", null, "Indore", null);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).sample()).isTrue();
        assertThat(rows.get(0).source()).contains("SAMPLE");
    }

    @Test
    @SuppressWarnings("unchecked")
    void multiPageFetchStopsAtPartialPageOrTotal() throws Exception {
        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String page1 = """
                {
                  "total": 3,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Sitamau APMC","commodity":"Soyabean","variety":"Yellow","grade":"FAQ","arrival_date":"%s","min_price":"4300","max_price":"4700","modal_price":"4500"},
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Shamgarh APMC","commodity":"Wheat","variety":"Lokwan","grade":"FAQ","arrival_date":"%s","min_price":"2300","max_price":"2500","modal_price":"2420"}
                  ]
                }
                """.formatted(todayDmy, todayDmy);
        String page2 = """
                {
                  "total": 3,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Mandsaur APMC","commodity":"Wheat","variety":"Sharbati","grade":"FAQ","arrival_date":"%s","min_price":"2600","max_price":"2900","modal_price":"2750"}
                  ]
                }
                """.formatted(todayDmy);

        HttpResponse<String> r1 = mock(HttpResponse.class);
        when(r1.statusCode()).thenReturn(200);
        when(r1.body()).thenReturn(page1);
        HttpResponse<String> r2 = mock(HttpResponse.class);
        when(r2.statusCode()).thenReturn(200);
        when(r2.body()).thenReturn(page2);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(r1, r2);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "FAKE_KEY", "https://example.test/mandi", 2, 10, 5, 0, "");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isTrue();
        assertThat(res.pagesFetched()).isEqualTo(2);
        assertThat(res.totalAvailable()).isEqualTo(3);
        assertThat(res.fetchedCount()).isEqualTo(3);
        assertThat(res.upsertedCount()).isEqualTo(3);
        assertThat(db).hasSize(3);
    }

    @Test
    @SuppressWarnings("unchecked")
    void stopsWhenTotalReachedEvenOnFullPage() throws Exception {
        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String exactPage = """
                {
                  "total": 2,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Sitamau APMC","commodity":"Soyabean","variety":"Yellow","grade":"FAQ","arrival_date":"%s","min_price":"4300","max_price":"4700","modal_price":"4500"},
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Shamgarh APMC","commodity":"Wheat","variety":"Lokwan","grade":"FAQ","arrival_date":"%s","min_price":"2300","max_price":"2500","modal_price":"2420"}
                  ]
                }
                """.formatted(todayDmy, todayDmy);

        HttpResponse<String> r1 = mock(HttpResponse.class);
        when(r1.statusCode()).thenReturn(200);
        when(r1.body()).thenReturn(exactPage);
        HttpResponse<String> shouldNotBeCalled = mock(HttpResponse.class);
        when(shouldNotBeCalled.statusCode()).thenReturn(500);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(r1, shouldNotBeCalled);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "FAKE_KEY", "https://example.test/mandi", 2, 10, 5, 0, "");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isTrue();
        assertThat(res.pagesFetched()).isEqualTo(1);
        assertThat(res.fetchedCount()).isEqualTo(2);
    }

    @Test
    @SuppressWarnings("unchecked")
    void midPaginationFailureKeepsAlreadySavedRowsAndReportsPartial() throws Exception {
        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String page1 = """
                {
                  "total": 4,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Sitamau APMC","commodity":"Soyabean","variety":"Yellow","grade":"FAQ","arrival_date":"%s","min_price":"4300","max_price":"4700","modal_price":"4500"},
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Shamgarh APMC","commodity":"Wheat","variety":"Lokwan","grade":"FAQ","arrival_date":"%s","min_price":"2300","max_price":"2500","modal_price":"2420"}
                  ]
                }
                """.formatted(todayDmy, todayDmy);

        HttpResponse<String> r1 = mock(HttpResponse.class);
        when(r1.statusCode()).thenReturn(200);
        when(r1.body()).thenReturn(page1);
        HttpResponse<String> r2Fail = mock(HttpResponse.class);
        when(r2Fail.statusCode()).thenReturn(503);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(r1, r2Fail);

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "SECRET_MID_KEY", "https://example.test/mandi", 2, 10, 5, 0, "");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isFalse();
        assertThat(res.pagesFetched()).isEqualTo(1);
        assertThat(res.fetchedCount()).isEqualTo(2);
        assertThat(res.upsertedCount()).isEqualTo(2);
        assertThat(res.message()).contains("Partial refresh").doesNotContain("SECRET_MID_KEY");
        assertThat(db).hasSize(2);
    }

    @Test
    @SuppressWarnings("unchecked")
    void configuredMarketsFetchAndCleanupOutOfScopeLiveRowsOnly() throws Exception {
        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        // Existing out-of-scope live row (should be deleted after successful refresh)
        MandiPrice outside = new MandiPrice();
        outside.setId(50L);
        outside.setCropName("Banana");
        outside.setMandiName("Kolkata APMC");
        outside.setDistrict("Kolkata");
        outside.setState("West Bengal");
        outside.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        outside.setModalPricePerQuintal(new BigDecimal("3000"));
        outside.setSource(AgmarknetMandiPriceProvider.AGMARKNET_SOURCE);
        outside.setSample(false);
        db.add(outside);

        // Existing sample row (MUST NEVER be deleted)
        MandiPrice sample = new MandiPrice();
        sample.setId(51L);
        sample.setCropName("Wheat");
        sample.setMandiName("Demo Mandi");
        sample.setDistrict("Nowhere");
        sample.setState("Demo");
        sample.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")));
        sample.setModalPricePerQuintal(new BigDecimal("2400"));
        sample.setSource(SampleMandiPriceProvider.SAMPLE_SOURCE);
        sample.setSample(true);
        db.add(sample);

        String mandsaurBody = """
                {
                  "total": 1,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Daloda APMC","commodity":"Soyabean","variety":"Yellow","grade":"FAQ","arrival_date":"%s","min_price":"7000","max_price":"7600","modal_price":"7400"}
                  ]
                }
                """.formatted(todayDmy);
        String indoreBody = """
                {
                  "total": 1,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Indore","market":"Indore APMC","commodity":"Wheat","variety":"Lokwan","grade":"FAQ","arrival_date":"%s","min_price":"2300","max_price":"2500","modal_price":"2420"}
                  ]
                }
                """.formatted(todayDmy);

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            String uri = req.uri().toString();
            HttpResponse<String> resp = mock(HttpResponse.class);
            when(resp.statusCode()).thenReturn(200);
            if (uri.contains("Mandsaur")) when(resp.body()).thenReturn(mandsaurBody);
            else if (uri.contains("Indore")) when(resp.body()).thenReturn(indoreBody);
            else when(resp.body()).thenReturn("{\"total\":0,\"records\":[]}");
            return resp;
        });

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "FAKE_KEY", "https://example.test/mandi", 100, 5, 5, 0, "", "Mandsaur,Indore");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isTrue();
        assertThat(res.fetchedCount()).isEqualTo(2);
        assertThat(res.deletedOutOfScopeCount()).isEqualTo(1);
        assertThat(db.stream().anyMatch(m -> m.getDistrict().equals("Kolkata"))).isFalse();
        assertThat(db.stream().anyMatch(MandiPrice::isSample)).isTrue();
        assertThat(db.stream().filter(m -> !m.isSample()).count()).isEqualTo(2);
    }

    @Test
    @SuppressWarnings("unchecked")
    void oneMarketFailureKeepsOtherMarketsAndSkipsCleanup() throws Exception {
        String todayDmy = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        MandiPrice oldLive = new MandiPrice();
        oldLive.setId(60L);
        oldLive.setCropName("Banana");
        oldLive.setMandiName("Old APMC");
        oldLive.setDistrict("Kolkata");
        oldLive.setState("West Bengal");
        oldLive.setPriceDate(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1));
        oldLive.setModalPricePerQuintal(new BigDecimal("2800"));
        oldLive.setSource(AgmarknetMandiPriceProvider.AGMARKNET_SOURCE);
        oldLive.setSample(false);
        db.add(oldLive);

        String mandsaurBody = """
                {
                  "total": 1,
                  "records": [
                    {"state":"Madhya Pradesh","district":"Mandsaur","market":"Sitamau APMC","commodity":"Soyabean","variety":"Yellow","grade":"FAQ","arrival_date":"%s","min_price":"7000","max_price":"7500","modal_price":"7290"}
                  ]
                }
                """.formatted(todayDmy);

        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenAnswer(inv -> {
            HttpRequest req = inv.getArgument(0);
            String uri = req.uri().toString();
            HttpResponse<String> resp = mock(HttpResponse.class);
            if (uri.contains("Indore")) {
                when(resp.statusCode()).thenReturn(503);
                when(resp.body()).thenReturn("service unavailable");
            } else {
                when(resp.statusCode()).thenReturn(200);
                when(resp.body()).thenReturn(mandsaurBody);
            }
            return resp;
        });

        AgmarknetMandiPriceProvider provider = new AgmarknetMandiPriceProvider(
                repo, crops, sampleFallback, mapper, httpClient,
                "FAKE_KEY", "https://example.test/mandi", 100, 5, 5, 0, "", "Mandsaur,Indore");

        MandiRefreshResponse res = provider.refresh(null, null, null);
        assertThat(res.success()).isFalse();
        assertThat(res.fetchedCount()).isEqualTo(1);
        assertThat(res.deletedOutOfScopeCount()).isEqualTo(0);
        // Both Mandsaur row and previous Kolkata row are preserved
        assertThat(db.stream().anyMatch(m -> m.getDistrict().equals("Mandsaur"))).isTrue();
        assertThat(db.stream().anyMatch(m -> m.getDistrict().equals("Kolkata"))).isTrue();
    }
}
