package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface TransportBookingRepository extends JpaRepository<TransportBooking,Long> { List<TransportBooking> findByBookedByIdOrProviderId(Long a,Long b); }
