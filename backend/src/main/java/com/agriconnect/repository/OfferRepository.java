package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OfferRepository extends JpaRepository<Offer,Long> { List<Offer> findByFromUserIdOrToUserIdOrderByCreatedAtDesc(Long a,Long b); }
