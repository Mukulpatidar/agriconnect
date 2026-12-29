package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FertilizerRecordRepository extends JpaRepository<FertilizerRecord,Long> { List<FertilizerRecord> findByCropSeasonIdOrderByApplicationDateAsc(Long id); }
