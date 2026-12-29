package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RequirementPhotoRepository extends JpaRepository<RequirementPhoto,Long> {
 List<RequirementPhoto> findByRequirementId(Long requirementId);
 List<RequirementPhoto> findByRequirementIdIn(List<Long> requirementIds);
 long countByRequirementId(Long requirementId);
}
