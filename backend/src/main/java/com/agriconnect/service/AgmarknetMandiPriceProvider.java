package com.agriconnect.service;

import com.agriconnect.dto.Dtos.MandiPriceResponse;
import com.agriconnect.dto.Dtos.MandiRefreshResponse;
import com.agriconnect.entity.Crop;
import com.agriconnect.entity.MandiPrice;
import com.agriconnect.repository.CropRepository;
import com.agriconnect.repository.MandiPriceRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Live Agmarknet mandi price provider backed by data.gov.in resource 9ef84268-d588-465a-a308-a864a43d0070.
 * Security rule: NEVER log, print, or include DATA_GOV_IN_API_KEY (or the full URL containing it) in logs or responses.
 */
@Service
@Primary
public class AgmarknetMandiPriceProvider implements MandiPriceProvider {
    private static final Logger log = LoggerFactory.getLogger(AgmarknetMandiPriceProvider.class);
    public static final String AGMARKNET_SOURCE = "Agmarknet (data.gov.in)";
    public static final String DEFAULT_RESOURCE_URL = "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070";

    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Map<String, String> COMMODITY_ALIASES = Map.ofEntries(
            Map.entry("soyabean", "Soybean"),
            Map.entry("soyabeans", "Soybean"),
            Map.entry("paddy(dhan)(common)", "Rice"),
            Map.entry("paddy(dhan)(basmati)", "Rice"),
            Map.entry("bengal gram(gram)(whole)", "Gram"),
            Map.entry("chana", "Gram"),
            Map.entry("red gram (tur)", "Tur"),
            Map.entry("arhar (tur/red gram)(whole)", "Tur")
    );

    private final MandiPriceRepository repo;
    private final CropRepository crops;
    private final SampleMandiPriceProvider sampleFallback;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String apiKey;
    private final String baseUrl;
    private final int pageSize;
    private final int maxPages;
    private final int timeoutSeconds;
    private final int maxRetries;
    private final String defaultState;

    @Autowired
    public AgmarknetMandiPriceProvider(
            MandiPriceRepository repo,
            CropRepository crops,
            SampleMandiPriceProvider sampleFallback,
            ObjectMapper objectMapper,
            @Value("${app.mandi.api-key:}") String apiKey,
            @Value("${app.mandi.base-url:" + DEFAULT_RESOURCE_URL + "}") String baseUrl,
            @Value("${app.mandi.page-size:1000}") int pageSize,
            @Value("${app.mandi.max-pages:30}") int maxPages,
            @Value("${app.mandi.timeout-seconds:15}") int timeoutSeconds,
            @Value("${app.mandi.max-retries:2}") int maxRetries,
            @Value("${app.mandi.default-state:}") String defaultState) {
        this(repo, crops, sampleFallback, objectMapper,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(Math.max(3, timeoutSeconds))).build(),
                apiKey, baseUrl, pageSize, maxPages, timeoutSeconds, maxRetries, defaultState);
    }

    public AgmarknetMandiPriceProvider(
            MandiPriceRepository repo,
            CropRepository crops,
            SampleMandiPriceProvider sampleFallback,
            ObjectMapper objectMapper,
            HttpClient httpClient,
            String apiKey,
            String baseUrl,
            int pageSize,
            int maxPages,
            int timeoutSeconds,
            int maxRetries,
            String defaultState) {
        this.repo = repo;
        this.crops = crops;
        this.sampleFallback = sampleFallback;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        this.apiKey = safe(apiKey);
        this.baseUrl = safe(baseUrl).isEmpty() ? DEFAULT_RESOURCE_URL : safe(baseUrl);
        this.pageSize = Math.max(1, Math.min(pageSize, 10000));
        this.maxPages = Math.max(1, Math.min(maxPages, 100));
        this.timeoutSeconds = Math.max(3, timeoutSeconds);
        this.maxRetries = Math.max(0, Math.min(maxRetries, 3));
        this.defaultState = safe(defaultState);
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    @Override
    public String sourceLabel() {
        if (isConfigured() && repo.existsBySampleFalse()) {
            return AGMARKNET_SOURCE;
        }
        return sampleFallback.sourceLabel();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MandiPriceResponse> prices(String crop, String district) {
        return prices(crop, null, district, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MandiPriceResponse> prices(String crop, String state, String district, String mandi) {
        // Never mix sample rows with real rows in a way that looks live.
        if (isConfigured() && repo.existsBySampleFalse()) {
            return repo.findBySampleAndCropNameContainingIgnoreCaseAndStateContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndMandiNameContainingIgnoreCaseOrderByPriceDateDescMandiNameAsc(
                            false, safe(crop), safe(state), safe(district), safe(mandi))
                    .stream().map(MandiPriceResponse::from).toList();
        }
        return sampleFallback.prices(crop, state, district, mandi);
    }

    @Override
    public MandiRefreshResponse refresh(String state, String district, String commodity) {
        if (!isConfigured()) {
            return new MandiRefreshResponse(0, 0, 0, null, findLatestDate(true), sampleFallback.sourceLabel(),
                    true, false,
                    "DATA_GOV_IN_API_KEY is not configured; keeping clearly labelled SAMPLE data.");
        }

        String effectiveState = safe(state).isEmpty() ? defaultState : safe(state);
        String effectiveDistrict = safe(district);
        String effectiveCommodity = safe(commodity);

        int fetched = 0;
        int upserted = 0;
        int pagesFetched = 0;
        Integer totalAvailable = null;

        try {
            for (int page = 0; page < maxPages; page++) {
                int offset = page * pageSize;
                String jsonBody = fetchPageWithRetry(effectiveState, effectiveDistrict, effectiveCommodity, pageSize, offset);
                JsonNode root = objectMapper.readTree(jsonBody);
                if (totalAvailable == null && root.hasNonNull("total")) {
                    int parsedTotal = root.path("total").asInt(-1);
                    if (parsedTotal >= 0) {
                        totalAvailable = parsedTotal;
                    }
                }
                JsonNode records = root.path("records");
                if (!records.isArray() || records.isEmpty()) {
                    break;
                }
                List<JsonNode> pageRecords = new ArrayList<>(records.size());
                for (JsonNode rec : records) {
                    pageRecords.add(rec);
                }
                pagesFetched++;
                fetched += pageRecords.size();
                upserted += upsertRecords(pageRecords);

                if (totalAvailable != null && offset + pageRecords.size() >= totalAvailable) {
                    break;
                }
                if (pageRecords.size() < pageSize) {
                    break;
                }
                sleepQuietly(150);
            }
        } catch (Exception e) {
            // Log safe message only — never log apiKey or full URL.
            log.warn("Agmarknet refresh interrupted after pagesFetched={}, fetched={}, upserted={}, totalAvailable={} ({}). Keeping already-saved data.",
                    pagesFetched, fetched, upserted, totalAvailable, e.getMessage());
            LocalDate latest = findLatestDate(false);
            boolean hasLive = repo.existsBySampleFalse();
            String prefix = fetched > 0
                    ? "Partial refresh: fetched " + fetched + " record(s) across " + pagesFetched
                      + " page(s) (upserted " + upserted + ") before error: "
                    : "Agmarknet refresh failed: ";
            return new MandiRefreshResponse(fetched, upserted, pagesFetched, totalAvailable, latest,
                    hasLive ? AGMARKNET_SOURCE : sampleFallback.sourceLabel(),
                    !hasLive, false,
                    prefix + e.getMessage() + ". Existing saved prices were kept intact.");
        }

        LocalDate latest = findLatestDate(false);
        log.info("Agmarknet refresh completed: pagesFetched={}, fetched={}, upserted={}, totalAvailable={}, latestPriceDate={}",
                pagesFetched, fetched, upserted, totalAvailable, latest);
        return new MandiRefreshResponse(fetched, upserted, pagesFetched, totalAvailable, latest, AGMARKNET_SOURCE,
                false, true,
                "Fetched " + fetched + " record(s) across " + pagesFetched + " page(s)"
                        + (totalAvailable != null ? " of " + totalAvailable : "")
                        + " and saved/updated " + upserted + " mandi price row(s).");
    }

    @Transactional
    public int upsertRecords(List<JsonNode> records) {
        Map<String, String> catalogByLower = loadCropCatalogMap();
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
        int upserted = 0;

        for (JsonNode rec : records) {
            String market = text(rec, "market");
            String commodity = text(rec, "commodity");
            String state = text(rec, "state");
            String district = text(rec, "district");
            String variety = text(rec, "variety");
            String grade = text(rec, "grade");
            LocalDate arrivalDate = parseDate(text(rec, "arrival_date"));
            if (market.isEmpty() || commodity.isEmpty() || state.isEmpty() || district.isEmpty() || arrivalDate == null) {
                continue;
            }

            String cropName = mapCommodityToCrop(commodity, catalogByLower);
            String normalizedVariety = variety.isEmpty() ? "" : variety;

            BigDecimal minPrice = parseDecimal(text(rec, "min_price"));
            BigDecimal maxPrice = parseDecimal(text(rec, "max_price"));
            BigDecimal modalPrice = parseDecimal(text(rec, "modal_price"));

            MandiPrice entity = repo.findByMandiNameAndCropNameAndVarietyAndPriceDate(
                    market, cropName, normalizedVariety, arrivalDate)
                    .orElseGet(MandiPrice::new);

            entity.setCropName(cropName);
            entity.setCommodityName(commodity);
            entity.setVariety(normalizedVariety);
            entity.setGrade(grade.isEmpty() ? null : grade);
            entity.setMandiName(market);
            entity.setDistrict(district);
            entity.setState(state);
            entity.setPriceDate(arrivalDate);
            entity.setMinPricePerQuintal(minPrice);
            entity.setMaxPricePerQuintal(maxPrice);
            entity.setModalPricePerQuintal(modalPrice);
            entity.setSource(AGMARKNET_SOURCE);
            entity.setSample(false);
            entity.setFetchedAt(now);
            repo.save(entity);
            upserted++;
        }
        return upserted;
    }

    private String fetchPageWithRetry(String state, String district, String commodity, int limit, int offset) throws Exception {
        String uriString = buildRequestUrl(state, district, commodity, limit, offset);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(uriString))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Accept", "application/json")
                .GET()
                .build();

        Exception lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return response.body();
                }
                if (status == 429 || status >= 500) {
                    lastError = new IllegalStateException("HTTP " + status + " from data.gov.in");
                    if (attempt < maxRetries) {
                        sleepQuietly(400L * (attempt + 1));
                        continue;
                    }
                    throw lastError;
                }
                throw new IllegalStateException("HTTP " + status + " from data.gov.in");
            } catch (Exception e) {
                lastError = e;
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                // Ensure the API key can never leak via an exception message.
                if (!apiKey.isEmpty()) {
                    msg = msg.replace(apiKey, "[REDACTED]");
                }
                if (attempt < maxRetries && !(msg.startsWith("HTTP 4") && !msg.startsWith("HTTP 429"))) {
                    sleepQuietly(400L * (attempt + 1));
                    continue;
                }
                throw new IllegalStateException(msg);
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("Unknown Agmarknet fetch error");
    }

    private String buildRequestUrl(String state, String district, String commodity, int limit, int offset) {
        StringBuilder sb = new StringBuilder(baseUrl);
        sb.append(baseUrl.contains("?") ? "&" : "?");
        sb.append("api-key=").append(enc(apiKey));
        sb.append("&format=json");
        sb.append("&limit=").append(limit);
        sb.append("&offset=").append(offset);
        if (!state.isEmpty()) sb.append("&filters[state]=").append(enc(state));
        if (!district.isEmpty()) sb.append("&filters[district]=").append(enc(district));
        if (!commodity.isEmpty()) sb.append("&filters[commodity]=").append(enc(commodity));
        return sb.toString();
    }

    private Map<String, String> loadCropCatalogMap() {
        Map<String, String> map = new HashMap<>();
        for (Crop c : crops.findAll()) {
            if (c.getName() != null && !c.getName().isBlank()) {
                map.put(c.getName().trim().toLowerCase(Locale.ROOT), c.getName().trim());
            }
        }
        return map;
    }

    String mapCommodityToCrop(String commodity, Map<String, String> catalogByLower) {
        String trimmed = commodity.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (catalogByLower.containsKey(lower)) {
            return catalogByLower.get(lower);
        }
        String alias = COMMODITY_ALIASES.get(lower);
        if (alias != null) {
            return catalogByLower.getOrDefault(alias.toLowerCase(Locale.ROOT), alias);
        }
        for (Map.Entry<String, String> entry : catalogByLower.entrySet()) {
            if (lower.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return trimmed;
    }

    private LocalDate findLatestDate(boolean sampleFlag) {
        return repo.findBySampleAndCropNameContainingIgnoreCaseAndStateContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndMandiNameContainingIgnoreCaseOrderByPriceDateDescMandiNameAsc(
                        sampleFlag, "", "", "", "")
                .stream().map(MandiPrice::getPriceDate).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private LocalDate parseDate(String raw) {
        if (raw.isEmpty()) return null;
        try {
            return LocalDate.parse(raw, DMY);
        } catch (DateTimeParseException ignored) {}
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private BigDecimal parseDecimal(String raw) {
        if (raw.isEmpty()) return null;
        try {
            return new BigDecimal(raw.replace(",", "").trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String text(JsonNode node, String field) {
        JsonNode child = node.path(field);
        return child.isMissingNode() || child.isNull() ? "" : child.asText("").trim();
    }

    private String enc(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }

    private String safe(String v) {
        return v == null ? "" : v.trim();
    }

    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
