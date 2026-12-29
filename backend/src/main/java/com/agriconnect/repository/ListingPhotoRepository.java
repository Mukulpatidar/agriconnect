package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ListingPhotoRepository extends JpaRepository<ListingPhoto,Long> {
 List<ListingPhoto> findByListingId(Long listingId);
 List<ListingPhoto> findByListingIdIn(List<Long> listingIds);
 long countByListingId(Long listingId);
}
