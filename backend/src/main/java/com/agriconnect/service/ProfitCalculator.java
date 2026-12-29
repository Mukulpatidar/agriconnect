package com.agriconnect.service;
import com.agriconnect.dto.Dtos.SeasonSummary;
import com.agriconnect.entity.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
/** PDF section 5.1: distinguishes estimated vs actual revenue; flags incomplete data. */
public final class ProfitCalculator {
 private ProfitCalculator(){}
 public static SeasonSummary summarise(CropSeason season,List<Expense> expenses){
  BigDecimal total=expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
  Map<ExpenseCategory,BigDecimal> byCat=expenses.stream().collect(Collectors.groupingBy(
    Expense::getCategory,()->new EnumMap<>(ExpenseCategory.class),
    Collectors.reducing(BigDecimal.ZERO,Expense::getAmount,BigDecimal::add)));
  boolean actual=season.getActualRevenue()!=null;
  BigDecimal revenue=actual?season.getActualRevenue()
    :(season.getEstimatedRevenue()==null?BigDecimal.ZERO:season.getEstimatedRevenue());
  boolean complete=actual && !expenses.isEmpty();
  return new SeasonSummary(season.getId(),season.getCropName(),season.getSeasonLabel(),total,byCat,
    revenue,actual,revenue.subtract(total),complete);}
}
