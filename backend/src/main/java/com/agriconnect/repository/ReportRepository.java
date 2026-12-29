package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ReportRepository extends JpaRepository<Report,Long> { List<Report> findAllByOrderByIdDesc(); }
