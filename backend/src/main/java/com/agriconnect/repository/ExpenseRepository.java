package com.agriconnect.repository;
import com.agriconnect.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ExpenseRepository extends JpaRepository<Expense,Long> {
 List<Expense> findByCropSeasonIdOrderByExpenseDateAsc(Long cropSeasonId);
 java.util.Optional<Expense> findByIdAndCropSeasonId(Long id,Long cropSeasonId);
}
