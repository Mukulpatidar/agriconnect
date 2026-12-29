package com.agriconnect.service;
import com.agriconnect.dto.Dtos.MandiPriceResponse;
import com.agriconnect.repository.MandiPriceRepository;
import org.springframework.stereotype.Service;
import java.util.List;
@Service
public class SampleMandiPriceProvider implements MandiPriceProvider {
 private final MandiPriceRepository repo;
 public SampleMandiPriceProvider(MandiPriceRepository repo){this.repo=repo;}
 public List<MandiPriceResponse> prices(String crop,String district){
  return repo.findByCropNameContainingIgnoreCaseAndDistrictContainingIgnoreCaseOrderByPriceDateDesc(
    crop==null?"":crop,district==null?"":district).stream().map(MandiPriceResponse::from).toList();}
 public String sourceLabel(){return "SAMPLE DATA (demo) - replace with Agmarknet/data.gov.in";}
}
