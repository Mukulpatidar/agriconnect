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
import java.util.concurrent.*;

/**
 * Live Agmarknet mandi price provider backed by data.gov.in resource 9ef84268-d588-465a-a308-a864a43d0070.
 * Supports AGMARKNET_MARKETS (comma-separated district/market names). Empty value = all-India mode.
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

    // Known parent districts for small/sub-yard markets so searching them also resolves via district filter.
    private static final Map<String, List<String>> MARKET_PARENT_DISTRICTS = Map.ofEntries(
            Map.entry("pipliya mandi", List.of("Mandsaur")),
            Map.entry("pipliya", List.of("Mandsaur")),
            Map.entry("daloda", List.of("Mandsaur")),
            Map.entry("jaora", List.of("Ratlam")),
            Map.entry("azadpur", List.of("Delhi", "NCT of Delhi")),
            Map.entry("vashi", List.of("Mumbai", "Thane", "Raigad")),
            Map.entry("vashi apmc", List.of("Mumbai", "Thane", "Raigad"))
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
    private final List<String> configuredMarkets;
    private final ExecutorService requestExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "agmarknet-http");
        t.setDaemon(true);
        return t;
    });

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
            @Value("${app.mandi.timeout-seconds:8}") int timeoutSeconds,
            @Value("${app.mandi.max-retries:1}") int maxRetries,
            @Value("${app.mandi.default-state:}") String defaultState,
            @Value("${app.mandi.markets:}") String marketsCsv) {
        this(repo, crops, sampleFallback, objectMapper,
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(Math.max(3, timeoutSeconds)))
                        .build(),
                apiKey, baseUrl, pageSize, maxPages, timeoutSeconds, maxRetries, defaultState, marketsCsv);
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
        this(repo, crops, sampleFallback, objectMapper, httpClient,
                apiKey, baseUrl, pageSize, maxPages, timeoutSeconds, maxRetries, defaultState, "");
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
            String defaultState,
            String marketsCsv) {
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
        this.configuredMarkets = parseMarkets(marketsCsv);
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public List<String> getConfiguredMarkets() {
        return configuredMarkets;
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
            return new MandiRefreshResponse(0, 0, 0, null, 0, findLatestDate(true), sampleFallback.sourceLabel(),
                    true, false,
                    "DATA_GOV_IN_API_KEY is not configured; keeping clearly labelled SAMPLE data.");
        }

        String effectiveState = safe(state).isEmpty() ? defaultState : safe(state);
        String effectiveDistrict = safe(district);
        String effectiveCommodity = safe(commodity);

        // If explicit request filter is provided, or AGMARKNET_MARKETS is empty -> single paginated query (all-India if no filters)
        if (!effectiveDistrict.isEmpty() || configuredMarkets.isEmpty()) {
            return refreshSingleQuery(effectiveState, effectiveDistrict, "", effectiveCommodity);
        }

        // Configured nearby/selected markets mode
        int totalFetched = 0;
        int totalUpserted = 0;
        int totalPages = 0;
        List<String> failedMarkets = new ArrayList<>();
        Set<String> queriedDistricts = new HashSet<>();

        for (String target : configuredMarkets) {
            String lower = target.toLowerCase(Locale.ROOT);
            long marketStart = System.currentTimeMillis();
            try {
                int marketFetched = 0;
                List<String> parents = MARKET_PARENT_DISTRICTS.getOrDefault(lower, List.of());
                if (!parents.isEmpty()) {
                    // Small/sub-yard market (e.g. Pipliya Mandi, Daloda, Jaora, Azadpur, Vashi):
                    // fetch its parent district(s) directly (already includes this market if reported today).
                    for (String parent : parents) {
                        if (queriedDistricts.add("d:" + parent.toLowerCase(Locale.ROOT))) {
                            PageResult pr = fetchAllPages(effectiveState, parent, "", effectiveCommodity);
                            totalPages += pr.pagesFetched;
                            totalFetched += pr.fetched;
                            totalUpserted += pr.upserted;
                            marketFetched += pr.fetched;
                        } else {
                            marketFetched += 1; // parent district already fetched
                        }
                    }
                } else if (queriedDistricts.add("d:" + lower)) {
                    // 1. Try filters[district]=target
                    PageResult dr = fetchAllPages(effectiveState, target, "", effectiveCommodity);
                    totalPages += dr.pagesFetched;
                    totalFetched += dr.fetched;
                    totalUpserted += dr.upserted;
                    marketFetched += dr.fetched;
                }

                // 2. If district filter returned 0 rows and no parent district was queried, try filters[market]=target
                if (marketFetched == 0 && parents.isEmpty()) {
                    PageResult mr = fetchAllPages(effectiveState, "", target, effectiveCommodity);
                    totalPages += mr.pagesFetched;
                    totalFetched += mr.fetched;
                    totalUpserted += mr.upserted;
                    marketFetched += mr.fetched;
                }
                log.info("Agmarknet market '{}' done: fetched={} ({} ms)", target, marketFetched, System.currentTimeMillis() - marketStart);
                sleepQuietly(100);
            } catch (Exception e) {
                failedMarkets.add(target);
                log.warn("Agmarknet refresh failed for market/district '{}' ({}). Continuing remaining markets.",
                        target, e.getMessage());
            }
        }

        int deleted = 0;
        boolean fullSuccess = failedMarkets.isEmpty();
        if (fullSuccess && totalFetched > 0) {
            deleted = cleanupOutOfScopeLiveRows();
        }

        LocalDate latest = findLatestDate(false);
        boolean hasLive = repo.existsBySampleFalse();
        String msg;
        if (fullSuccess) {
            msg = "Fetched " + totalFetched + " record(s) across " + totalPages + " page(s) for "
                    + configuredMarkets.size() + " configured market(s); upserted " + totalUpserted
                    + ", removed " + deleted + " out-of-scope live row(s).";
            log.info("Agmarknet configured-markets refresh completed: markets={}, pages={}, fetched={}, upserted={}, deletedOutOfScope={}, latestDate={}",
                    configuredMarkets.size(), totalPages, totalFetched, totalUpserted, deleted, latest);
        } else {
            msg = "Partial refresh: fetched " + totalFetched + " record(s) across " + totalPages
                    + " page(s) (upserted " + totalUpserted + "). Failed markets (" + failedMarkets.size()
                    + "): " + String.join(", ", failedMarkets) + ". Old data kept intact.";
            log.warn("Agmarknet configured-markets refresh partial: failed={}, fetched={}, upserted={}",
                    failedMarkets.size(), totalFetched, totalUpserted);
        }

        return new MandiRefreshResponse(totalFetched, totalUpserted, totalPages, null, deleted,
                latest, hasLive ? AGMARKNET_SOURCE : sampleFallback.sourceLabel(),
                !hasLive, fullSuccess, msg);
    }

    private MandiRefreshResponse refreshSingleQuery(String state, String district, String market, String commodity) {
        try {
            PageResult res = fetchAllPages(state, district, market, commodity);
            LocalDate latest = findLatestDate(false);
            log.info("Agmarknet refresh completed: pagesFetched={}, fetched={}, upserted={}, totalAvailable={}, latestPriceDate={}",
                    res.pagesFetched, res.fetched, res.upserted, res.totalAvailable, latest);
            return new MandiRefreshResponse(res.fetched, res.upserted, res.pagesFetched, res.totalAvailable, 0,
                    latest, AGMARKNET_SOURCE, false, true,
                    "Fetched " + res.fetched + " record(s) across " + res.pagesFetched + " page(s)"
                            + (res.totalAvailable != null ? " of " + res.totalAvailable : "")
                            + " and saved/updated " + res.upserted + " mandi price row(s).");
        } catch (PartialFetchException e) {
            log.warn("Agmarknet refresh interrupted after pagesFetched={}, fetched={}, upserted={}, totalAvailable={} ({}). Keeping already-saved data.",
                    e.result.pagesFetched, e.result.fetched, e.result.upserted, e.result.totalAvailable, e.getMessage());
            LocalDate latest = findLatestDate(false);
            boolean hasLive = repo.existsBySampleFalse();
            String prefix = e.result.fetched > 0
                    ? "Partial refresh: fetched " + e.result.fetched + " record(s) across " + e.result.pagesFetched
                      + " page(s) (upserted " + e.result.upserted + ") before error: "
                    : "Agmarknet refresh failed: ";
            return new MandiRefreshResponse(e.result.fetched, e.result.upserted, e.result.pagesFetched,
                    e.result.totalAvailable, 0, latest,
                    hasLive ? AGMARKNET_SOURCE : sampleFallback.sourceLabel(),
                    !hasLive, false,
                    prefix + e.getMessage() + ". Existing saved prices were kept intact.");
        }
    }

    private PageResult fetchAllPages(String state, String district, String market, String commodity) {
        int fetched = 0;
        int upserted = 0;
        int pagesFetched = 0;
        Integer totalAvailable = null;

        try {
            for (int page = 0; page < maxPages; page++) {
                int offset = page * pageSize;
                String jsonBody = fetchPageWithRetry(state, district, market, commodity, pageSize, offset);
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
            return new PageResult(fetched, upserted, pagesFetched, totalAvailable);
        } catch (Exception e) {
            throw new PartialFetchException(e.getMessage(), new PageResult(fetched, upserted, pagesFetched, totalAvailable));
        }
    }

    @Transactional
    public int cleanupOutOfScopeLiveRows() {
        if (configuredMarkets.isEmpty()) {
            return 0;
        }
        List<MandiPrice> liveRows = repo.findBySampleFalse();
        List<MandiPrice> toDelete = liveRows.stream()
                .filter(row -> !matchesConfiguredMarket(row))
                .toList();
        if (!toDelete.isEmpty()) {
            log.info("Cleaning up {} out-of-scope live mandi price row(s)...", toDelete.size());
            repo.deleteAllInBatch(toDelete);
        }
        return toDelete.size();
    }

    boolean matchesConfiguredMarket(MandiPrice row) {
        String district = safe(row.getDistrict()).toLowerCase(Locale.ROOT);
        String mandi = safe(row.getMandiName()).toLowerCase(Locale.ROOT);
        for (String target : configuredMarkets) {
            String t = target.toLowerCase(Locale.ROOT);
            if (district.equals(t) || district.contains(t) || mandi.contains(t)) {
                return true;
            }
            // Strip suffixes like "mandi" or "apmc" for loose matching (e.g. "Pipliya Mandi" -> "pipliya")
            String core = t.replace("mandi", "").replace("apmc", "").trim();
            if (core.length() >= 4 && (district.contains(core) || mandi.contains(core))) {
                return true;
            }
        }
        return false;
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

    private String fetchPageWithRetry(String state, String district, String market, String commodity, int limit, int offset) throws Exception {
        String uriString = buildRequestUrl(state, district, market, commodity, limit, offset);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(uriString))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Accept", "application/json")
                .GET()
                .build();

        Exception lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            Future<HttpResponse<String>> future = null;
            try {
                future = requestExecutor.submit(() ->
                        httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)));
                HttpResponse<String> response = future.get(timeoutSeconds + 2L, TimeUnit.SECONDS);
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
                if (future != null) {
                    future.cancel(true);
                }
                lastError = e;
                String msg = e instanceof TimeoutException
                        ? "Timed out after " + timeoutSeconds + "s"
                        : (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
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

    private String buildRequestUrl(String state, String district, String market, String commodity, int limit, int offset) {
        StringBuilder sb = new StringBuilder(baseUrl);
        sb.append(baseUrl.contains("?") ? "&" : "?");
        sb.append("api-key=").append(enc(apiKey));
        sb.append("&format=json");
        sb.append("&limit=").append(limit);
        sb.append("&offset=").append(offset);
        if (!state.isEmpty()) sb.append("&filters[state]=").append(enc(state));
        if (!district.isEmpty()) sb.append("&filters[district]=").append(enc(district));
        if (!market.isEmpty()) sb.append("&filters[market]=").append(enc(market));
        if (!commodity.isEmpty()) sb.append("&filters[commodity]=").append(enc(commodity));
        return sb.toString();
    }

    private List<String> parseMarkets(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        List<String> list = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String part : csv.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty() && seen.add(trimmed.toLowerCase(Locale.ROOT))) {
                list.add(trimmed);
            }
        }
        return list;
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
        try { return LocalDate.parse(raw, DMY); } catch (DateTimeParseException ignored) {}
        try { return LocalDate.parse(raw); } catch (DateTimeParseException ignored) { return null; }
    }

    private BigDecimal parseDecimal(String raw) {
        if (raw.isEmpty()) return null;
        try { return new BigDecimal(raw.replace(",", "").trim()); } catch (NumberFormatException ignored) { return null; }
    }

    private String text(JsonNode node, String field) {
        JsonNode child = node.path(field);
        return child.isMissingNode() || child.isNull() ? "" : child.asText("").trim();
    }

    private String enc(String v) { return URLEncoder.encode(v, StandardCharsets.UTF_8).replace("+", "%20"); }
    private String safe(String v) { return v == null ? "" : v.trim(); }
    private void sleepQuietly(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private record PageResult(int fetched, int upserted, int pagesFetched, Integer totalAvailable) {}
    private static class PartialFetchException extends RuntimeException {
        final PageResult result;
        PartialFetchException(String message, PageResult result) { super(message); this.result = result; }
    }
}
