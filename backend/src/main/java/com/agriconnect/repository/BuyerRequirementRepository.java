package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface BuyerRequirementRepository extends JpaRepository<BuyerRequirement,Long> {
 Page<BuyerRequirement> findByCropNameContainingIgnoreCaseAndDeliveryDistrictContainingIgnoreCaseAndStatus(
   String crop,String district,RequirementStatus status,Pageable pageable);
 Page<BuyerRequirement> findByBuyer_Id(Long buyerId,Pageable pageable);
 List<BuyerRequirement> findAllByBuyer_Id(Long buyerId);
 List<BuyerRequirement> findByStatusAndCropNameIgnoreCase(RequirementStatus s,String crop);
}
