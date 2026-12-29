package com.agriconnect.service;
import com.agriconnect.dto.Dtos.MandiPriceResponse;
import java.util.List;
/**
 * Adapter boundary for mandi prices (PDF section 3.4).
 * Today: SampleMandiPriceProvider reads seeded SAMPLE rows from DB.
 * Later: implement AgmarknetMandiPriceProvider calling data.gov.in AGMARKNET API
 * (resource: "Current daily price of various commodities", API key via env DATA_GOV_IN_API_KEY),
 * map min/max/modal price + market + arrival date, keep source + date on every row.
 * No controller/frontend change needed when swapping.
 */
public interface MandiPriceProvider {
 List<MandiPriceResponse> prices(String crop,String district);
 String sourceLabel();
}
