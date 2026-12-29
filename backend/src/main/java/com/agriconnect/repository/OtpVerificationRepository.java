package com.agriconnect.repository;

import com.agriconnect.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    Optional<OtpVerification> findTopByMobileOrderByCreatedAtDescIdDesc(String mobile);
    Optional<OtpVerification> findTopByMobileAndVerifiedTrueAndConsumedFalseOrderByVerifiedAtDescIdDesc(String mobile);
    long countByMobileAndCreatedAtAfter(String mobile, LocalDateTime since);
}
