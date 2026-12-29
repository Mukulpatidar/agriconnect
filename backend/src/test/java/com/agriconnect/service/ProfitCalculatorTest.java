package com.agriconnect.service;
import com.agriconnect.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class ProfitCalculatorTest {
 private Expense expense(ExpenseCategory c,String amt){
  Expense e=new Expense();e.setCategory(c);e.setAmount(new BigDecimal(amt));return e;}
 @Test void estimatedRevenueIsFlaggedIncomplete(){
  CropSeason s=new CropSeason();s.setCropName("Soybean");s.setSeasonLabel("Kharif");
  s.setEstimatedRevenue(new BigDecimal("100000"));
  var summary=ProfitCalculator.summarise(s,List.of(
   expense(ExpenseCategory.SEEDS,"10000"),expense(ExpenseCategory.FERTILIZER,"5000")));
  assertEquals(new BigDecimal("15000"),summary.totalExpenses());
  assertEquals(new BigDecimal("85000"),summary.netResult());
  assertFalse(summary.revenueIsActual()); assertFalse(summary.complete());}
 @Test void actualRevenueCompletesSummary(){
  CropSeason s=new CropSeason();s.setCropName("Wheat");s.setSeasonLabel("Rabi");
  s.setActualRevenue(new BigDecimal("80000"));
  var summary=ProfitCalculator.summarise(s,List.of(expense(ExpenseCategory.LABOUR,"20000")));
  assertTrue(summary.complete()); assertEquals(new BigDecimal("60000"),summary.netResult());}
}
