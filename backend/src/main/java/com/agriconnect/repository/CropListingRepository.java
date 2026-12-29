package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.*;
public interface CropListingRepository extends JpaRepository<CropListing,Long> {
 @Query("""
   select l from CropListing l
   where lower(l.cropName) like lower(concat('%', :crop, '%'))
   and lower(l.district) like lower(concat('%', :district, '%'))
   and l.status = :status
   and (:minPrice is null or l.expectedPricePerQuintal >= :minPrice)
   and (:maxPrice is null or l.expectedPricePerQuintal <= :maxPrice)
   and (:minQuantity is null or l.quantityQuintals >= :minQuantity)
   and (:maxQuantity is null or l.quantityQuintals <= :maxQuantity)
   """)
 Page<CropListing> search(@Param("crop") String crop,@Param("district") String district,
   @Param("status") ListingStatus status,@Param("minPrice") BigDecimal minPrice,
   @Param("maxPrice") BigDecimal maxPrice,@Param("minQuantity") BigDecimal minQuantity,
   @Param("maxQuantity") BigDecimal maxQuantity,Pageable pageable);
 Page<CropListing> findByFarmer_Id(Long farmerId,Pageable pageable);
 List<CropListing> findAllByFarmer_Id(Long farmerId);
 List<CropListing> findByStatusAndCropNameIgnoreCase(ListingStatus s,String crop);
}
