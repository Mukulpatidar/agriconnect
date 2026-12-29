package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SavedConnectionRepository extends JpaRepository<SavedConnection,Long> { List<SavedConnection> findByOwnerId(Long ownerId); boolean existsByOwnerIdAndConnectionId(Long o,Long c); }
