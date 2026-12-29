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
  assertNull(summary.netResult());
  assertEquals(new BigDecimal("100000"),summary.estimatedRevenue());
  assertFalse(summary.complete());}
 @Test void actualRevenueCompletesSummary(){
  CropSeason s=new CropSeason();s.setCropName("Wheat");s.setSeasonLabel("Rabi");
  s.setActualRevenue(new BigDecimal("80000"));
  var summary=ProfitCalculator.summarise(s,List.of(expense(ExpenseCategory.LABOUR,"20000")));
  assertTrue(summary.complete()); assertEquals(new BigDecimal("60000"),summary.netResult());
  assertEquals(new BigDecimal("80000"),summary.actualRevenue());}

 @Test void saleEntriesDetermineActualIncomeAndNetResult(){
  CropSeason season=new CropSeason();season.setCropName("Soybean");season.setSeasonLabel("Kharif");
  season.setEstimatedRevenue(new BigDecimal("60000"));
  HarvestSale sale=new HarvestSale();sale.setQuantitySoldQuintals(new BigDecimal("12.5"));
  sale.setPricePerQuintal(new BigDecimal("4000"));
  var summary=ProfitCalculator.summarise(season,List.of(expense(ExpenseCategory.SEEDS,"10000"),
    expense(ExpenseCategory.FERTILIZER,"5000")),List.of(sale));
  assertEquals(new BigDecimal("15000"),summary.totalExpenses());
  assertEquals(new BigDecimal("50000.0"),summary.actualRevenue());
  assertEquals(new BigDecimal("35000.0"),summary.netResult());
  assertTrue(summary.complete());
 }

 @Test void missingSalesOrExpensesNeverProducesExactProfit(){
  CropSeason season=new CropSeason();season.setCropName("Wheat");season.setSeasonLabel("Rabi");
  var noSales=ProfitCalculator.summarise(season,List.of(expense(ExpenseCategory.SEEDS,"1000")));
  HarvestSale sale=new HarvestSale();sale.setQuantitySoldQuintals(BigDecimal.ONE);
  sale.setPricePerQuintal(new BigDecimal("500"));
  var noExpenses=ProfitCalculator.summarise(season,List.of(),List.of(sale));
  assertFalse(noSales.complete());assertNull(noSales.netResult());
  assertFalse(noExpenses.complete());assertNull(noExpenses.netResult());
 }
}
