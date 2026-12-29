package com.agriconnect.service;

import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class FarmService {
 private final CropSeasonRepository seasons;
 private final ExpenseRepository expenses;
 private final HarvestSaleRepository sales;
 private final FertilizerRecordRepository fertilizers;
 private final CropTreatmentRepository treatments;
 private final CurrentUserService current;

 public FarmService(CropSeasonRepository seasons,ExpenseRepository expenses,HarvestSaleRepository sales,
   FertilizerRecordRepository fertilizers,CropTreatmentRepository treatments,CurrentUserService current){
  this.seasons=seasons;
  this.expenses=expenses;
  this.sales=sales;
  this.fertilizers=fertilizers;
  this.treatments=treatments;
  this.current=current;
 }

 @Transactional
 public CropSeasonResponse createSeason(CropSeasonRequest request){
  User farmer=requireFarmer();
  CropSeason season=new CropSeason();
  season.setFarmer(farmer);
  season.setCropName(request.cropName().trim());
  season.setSeasonLabel(request.seasonLabel().trim());
  season.setSeasonYear(request.seasonYear());
  season.setSowingDate(request.sowingDate());
  season.setLandSize(request.landSize());
  season.setLandUnit(request.landUnit());
  season.setEstimatedRevenue(request.estimatedRevenue());
  return CropSeasonResponse.from(seasons.save(season));
 }

 public List<CropSeasonResponse> mySeasons(){
  User farmer=requireFarmer();
  return seasons.findByFarmerIdOrderByIdDesc(farmer.getId()).stream()
    .map(CropSeasonResponse::from).toList();
 }

 public CropSeasonResponse season(Long seasonId){
  return CropSeasonResponse.from(ownSeason(seasonId));
 }

 @Transactional
 public ExpenseResponse addExpense(Long seasonId,ExpenseRequest request){
  Expense expense=new Expense();
  expense.setCropSeason(ownSeason(seasonId));
  applyExpense(expense,request);
  return ExpenseResponse.from(expenses.save(expense));
 }

 @Transactional
 public ExpenseResponse updateExpense(Long seasonId,Long expenseId,ExpenseRequest request){
  ownSeason(seasonId);
  Expense expense=expenses.findByIdAndCropSeasonId(expenseId,seasonId)
    .orElseThrow(()->ApiException.notFound("Expense not found"));
  applyExpense(expense,request);
  return ExpenseResponse.from(expenses.save(expense));
 }

 @Transactional
 public void deleteExpense(Long seasonId,Long expenseId){
  ownSeason(seasonId);
  Expense expense=expenses.findByIdAndCropSeasonId(expenseId,seasonId)
    .orElseThrow(()->ApiException.notFound("Expense not found"));
  expenses.delete(expense);
 }

 public List<ExpenseResponse> expensesOf(Long seasonId){
  ownSeason(seasonId);
  return expenses.findByCropSeasonIdOrderByExpenseDateAsc(seasonId).stream()
    .map(ExpenseResponse::from).toList();
 }

 @Transactional
 public HarvestSaleResponse addSale(Long seasonId,HarvestSaleRequest request){
  HarvestSale sale=new HarvestSale();
  sale.setCropSeason(ownSeason(seasonId));
  sale.setQuantitySoldQuintals(request.quantitySoldQuintals());
  sale.setPricePerQuintal(request.pricePerQuintal());
  sale.setSaleDate(request.saleDate());
  sale.setBuyerNote(request.buyerNote());
  return HarvestSaleResponse.from(sales.save(sale));
 }

 public List<HarvestSaleResponse> salesOf(Long seasonId){
  ownSeason(seasonId);
  return sales.findByCropSeasonIdOrderBySaleDateAsc(seasonId).stream()
    .map(HarvestSaleResponse::from).toList();
 }

 public SeasonSummary summary(Long seasonId){
  CropSeason season=ownSeason(seasonId);
  return summarize(season);
 }

 public FarmSummary overallSummary(){
  User farmer=requireFarmer();
  List<SeasonSummary> summaries=seasons.findByFarmerIdOrderByIdDesc(farmer.getId()).stream()
    .map(this::summarize).toList();
  BigDecimal totalExpenses=summaries.stream().map(SeasonSummary::totalExpenses)
    .reduce(BigDecimal.ZERO,BigDecimal::add);
  BigDecimal estimatedRevenue=summaries.stream().map(SeasonSummary::estimatedRevenue)
    .filter(value->value!=null).reduce(BigDecimal.ZERO,BigDecimal::add);
  BigDecimal actualRevenue=summaries.stream().map(SeasonSummary::actualRevenue)
    .reduce(BigDecimal.ZERO,BigDecimal::add);
  boolean complete=!summaries.isEmpty()&&summaries.stream().allMatch(SeasonSummary::complete);
  BigDecimal netResult=complete?actualRevenue.subtract(totalExpenses):null;
  return new FarmSummary(totalExpenses,estimatedRevenue,actualRevenue,netResult,complete,summaries);
 }

 @Transactional
 public FertilizerResponse addFertilizer(Long seasonId,FertilizerRequest request){
  FertilizerRecord fertilizer=new FertilizerRecord();
  fertilizer.setCropSeason(ownSeason(seasonId));
  fertilizer.setFertilizerName(request.fertilizerName().trim());
  fertilizer.setQuantity(request.quantity());
  fertilizer.setCost(request.cost());
  fertilizer.setApplicationDate(request.applicationDate());
  fertilizer.setObservation(request.observation());
  return FertilizerResponse.from(fertilizers.save(fertilizer));
 }

 public List<FertilizerResponse> fertilizersOf(Long seasonId){
  ownSeason(seasonId);
  return fertilizers.findByCropSeasonIdOrderByApplicationDateAsc(seasonId).stream()
    .map(FertilizerResponse::from).toList();
 }

 @Transactional
 public TreatmentResponse addTreatment(Long seasonId,TreatmentRequest request){
  CropTreatment treatment=new CropTreatment();
  treatment.setCropSeason(ownSeason(seasonId));
  treatment.setDiseaseOrPest(request.diseaseOrPest().trim());
  treatment.setObservedDate(request.observedDate());
  treatment.setTreatmentName(request.treatmentName());
  treatment.setQuantity(request.quantity());
  treatment.setCost(request.cost());
  treatment.setApplicationDate(request.applicationDate());
  treatment.setObservation(request.observation());
  treatment.setPhotoUrl(request.photoUrl());
  return TreatmentResponse.from(treatments.save(treatment));
 }

 public List<TreatmentResponse> treatmentsOf(Long seasonId){
  ownSeason(seasonId);
  return treatments.findByCropSeasonIdOrderByApplicationDateAsc(seasonId).stream()
    .map(TreatmentResponse::from).toList();
 }

 public VoiceParseResponse parseVoice(VoiceParseRequest request){
  requireFarmer();
  return VoiceExpenseParser.parse(request.transcript());
 }

 private SeasonSummary summarize(CropSeason season){
  return ProfitCalculator.summarise(season,
    expenses.findByCropSeasonIdOrderByExpenseDateAsc(season.getId()),
    sales.findByCropSeasonIdOrderBySaleDateAsc(season.getId()));
 }

 private void applyExpense(Expense expense,ExpenseRequest request){
  expense.setCategory(request.category());
  expense.setAmount(request.amount());
  expense.setExpenseDate(request.expenseDate());
  expense.setNote(request.note());
 }

 private CropSeason ownSeason(Long seasonId){
  User farmer=requireFarmer();
  CropSeason season=seasons.findById(seasonId)
    .orElseThrow(()->ApiException.notFound("Crop season not found"));
  if(!season.getFarmer().getId().equals(farmer.getId())){
   throw ApiException.forbidden("Farm records are private");
  }
  return season;
 }

 private User requireFarmer(){
  User user=current.require();
  if(user.getRole()!=Role.FARMER){
   throw ApiException.forbidden("Farm records are only available to farmers");
  }
  return user;
 }
}
