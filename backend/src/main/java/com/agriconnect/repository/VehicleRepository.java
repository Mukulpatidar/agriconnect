package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface VehicleRepository extends JpaRepository<Vehicle,Long> { List<Vehicle> findByProviderId(Long providerId); List<Vehicle> findByVehicleTypeContainingIgnoreCase(String type); }
