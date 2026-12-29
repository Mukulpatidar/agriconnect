package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CropRepository extends JpaRepository<Crop,Long> { List<Crop> findAllByOrderByNameAsc(); }
