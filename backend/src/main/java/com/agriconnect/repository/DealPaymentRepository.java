package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.*;
public interface DealPaymentRepository extends JpaRepository<DealPayment,Long> {
 List<DealPayment> findByDealIdOrderByPaymentDateAsc(Long dealId);
 @Query("select coalesce(sum(p.amount), 0) from DealPayment p where p.deal.id = :dealId")
 BigDecimal sumAmountByDealId(@Param("dealId") Long dealId);
}
