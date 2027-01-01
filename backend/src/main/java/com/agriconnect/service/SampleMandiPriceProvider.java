package com.agriconnect.service;
import com.agriconnect.dto.Dtos.MandiPriceResponse;
import com.agriconnect.repository.MandiPriceRepository;
import org.springframework.stereotype.Service;
import java.util.List;
@Service
public class SampleMandiPriceProvider implements MandiPriceProvider {
 public static final String SAMPLE_SOURCE = "SAMPLE DATA (demo) - not live Agmarknet price";
 private final MandiPriceRepository repo;
 public SampleMandiPriceProvider(MandiPriceRepository repo){this.repo=repo;}
 @Override
 public List<MandiPriceResponse> prices(String crop,String district){
  return prices(crop,null,district,null);}
 @Override
 public List<MandiPriceResponse> prices(String crop,String state,String district,String mandi){
  return repo.findBySampleAndCropNameContainingIgnoreCaseAndStateContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndMandiNameContainingIgnoreCaseOrderByPriceDateDescMandiNameAsc(
    true,safe(crop),safe(state),safe(district),safe(mandi))
    .stream().map(MandiPriceResponse::from).toList();}
 @Override
 public String sourceLabel(){return SAMPLE_SOURCE;}
 private String safe(String v){return v==null?"":v.trim();}
}
