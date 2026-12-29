package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MandiPriceRepository extends JpaRepository<MandiPrice,Long> { List<MandiPrice> findByCropNameContainingIgnoreCaseAndDistrictContainingIgnoreCaseOrderByPriceDateDesc(String crop,String district); }
