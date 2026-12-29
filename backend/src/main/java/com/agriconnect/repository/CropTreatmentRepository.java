package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CropTreatmentRepository extends JpaRepository<CropTreatment,Long> { List<CropTreatment> findByCropSeasonIdOrderByApplicationDateAsc(Long id); }
