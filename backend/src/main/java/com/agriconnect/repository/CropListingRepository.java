package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CropListingRepository extends JpaRepository<CropListing,Long> { Page<CropListing> findByCropNameContainingIgnoreCaseAndDistrictContainingIgnoreCaseAndStatus(String crop,String district,ListingStatus status,Pageable p); List<CropListing> findByStatusAndCropNameIgnoreCase(ListingStatus s,String crop); }
