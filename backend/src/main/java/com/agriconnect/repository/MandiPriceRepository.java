package com.agriconnect.repository;
import com.agriconnect.entity.MandiPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface MandiPriceRepository extends JpaRepository<MandiPrice,Long> {
 List<MandiPrice> findByCropNameContainingIgnoreCaseAndDistrictContainingIgnoreCaseOrderByPriceDateDesc(String crop,String district);
 List<MandiPrice> findBySampleAndCropNameContainingIgnoreCaseAndStateContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndMandiNameContainingIgnoreCaseOrderByPriceDateDescMandiNameAsc(
   boolean sample,String crop,String state,String district,String mandi);
 boolean existsBySampleFalse();
 List<MandiPrice> findBySampleFalse();
 Optional<MandiPrice> findByMandiNameAndCropNameAndVarietyAndPriceDate(
   String mandiName,String cropName,String variety,LocalDate priceDate);
}
