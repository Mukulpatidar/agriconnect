package com.agriconnect.service;
import com.agriconnect.dto.Dtos.SeasonSummary;
import com.agriconnect.entity.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public final class ProfitCalculator {
 private ProfitCalculator(){}
 public static SeasonSummary summarise(CropSeason season,List<Expense> expenses){
  return summarise(season,expenses,List.of());
 }
 public static SeasonSummary summarise(CropSeason season,List<Expense> expenses,List<HarvestSale> sales){
  BigDecimal totalExpenses=expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
  Map<ExpenseCategory,BigDecimal> byCat=expenses.stream().collect(Collectors.groupingBy(
    Expense::getCategory,()->new EnumMap<>(ExpenseCategory.class),
    Collectors.reducing(BigDecimal.ZERO,Expense::getAmount,BigDecimal::add)));
  BigDecimal saleIncome=sales.stream()
    .map(s->s.getQuantitySoldQuintals().multiply(s.getPricePerQuintal()))
    .reduce(BigDecimal.ZERO,BigDecimal::add);
  boolean hasActualRevenue=!sales.isEmpty()||season.getActualRevenue()!=null;
  BigDecimal actualRevenue=!sales.isEmpty()?saleIncome
    :season.getActualRevenue()==null?BigDecimal.ZERO:season.getActualRevenue();
  List<String> missing=new ArrayList<>();
  if(!hasActualRevenue) missing.add("No sale income recorded");
  if(expenses.isEmpty()) missing.add("No expenses recorded");
  boolean complete=missing.isEmpty();
  BigDecimal netResult=complete?actualRevenue.subtract(totalExpenses):null;
  return new SeasonSummary(season.getId(),season.getCropName(),season.getSeasonLabel(),season.getSeasonYear(),
    totalExpenses,byCat,season.getEstimatedRevenue(),actualRevenue,netResult,complete,String.join("; ",missing));}
}
