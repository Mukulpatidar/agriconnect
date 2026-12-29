package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface DealPaymentRepository extends JpaRepository<DealPayment,Long> { List<DealPayment> findByDealIdOrderByPaymentDateAsc(Long dealId); }
