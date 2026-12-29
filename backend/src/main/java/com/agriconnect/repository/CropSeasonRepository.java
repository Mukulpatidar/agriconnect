package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CropSeasonRepository extends JpaRepository<CropSeason,Long> { List<CropSeason> findByFarmerIdOrderByIdDesc(Long farmerId); }
