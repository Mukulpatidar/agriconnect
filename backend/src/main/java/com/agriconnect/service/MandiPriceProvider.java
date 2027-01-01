package com.agriconnect.service;
import com.agriconnect.dto.Dtos.MandiPriceResponse;
import com.agriconnect.dto.Dtos.MandiRefreshResponse;
import java.util.List;
/**
 * Adapter boundary for mandi prices (PDF section 3.4).
 * AgmarknetMandiPriceProvider fetches daily prices from data.gov.in when DATA_GOV_IN_API_KEY is set,
 * and falls back cleanly to clearly-labelled SAMPLE rows from SampleMandiPriceProvider otherwise.
 */
public interface MandiPriceProvider {
 List<MandiPriceResponse> prices(String crop,String district);
 default List<MandiPriceResponse> prices(String crop,String state,String district,String mandi){
  return prices(crop,district);
 }
 String sourceLabel();
 default MandiRefreshResponse refresh(String state,String district,String commodity){
  return new MandiRefreshResponse(0,0,0,null,0,null,sourceLabel(),true,false,
    "Live Agmarknet refresh unavailable; showing clearly labelled sample data.");
 }
}
