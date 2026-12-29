package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface DealRepository extends JpaRepository<Deal,Long> {
 List<Deal> findByFarmerIdOrBuyerIdOrderByCreatedAtDesc(Long farmerId,Long buyerId);
 List<Deal> findByFarmerIdAndBuyerIdOrderByCreatedAtDesc(Long farmerId,Long buyerId);
 boolean existsByAcceptedOfferId(Long offerId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select d from Deal d where d.id = :id")
 Optional<Deal> findByIdForUpdate(@Param("id") Long id);
}
