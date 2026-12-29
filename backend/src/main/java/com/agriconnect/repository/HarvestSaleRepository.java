package com.agriconnect.repository;

import com.agriconnect.entity.HarvestSale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HarvestSaleRepository extends JpaRepository<HarvestSale, Long> {
    List<HarvestSale> findByCropSeasonIdOrderBySaleDateAsc(Long cropSeasonId);
}
