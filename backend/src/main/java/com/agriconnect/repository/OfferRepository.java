package com.agriconnect.repository;
import com.agriconnect.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface OfferRepository extends JpaRepository<Offer,Long> {
 List<Offer> findByFromUserIdOrToUserIdOrderByCreatedAtDesc(Long a,Long b);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select o from Offer o where o.id = :id")
 Optional<Offer> findByIdForUpdate(@Param("id") Long id);
}
