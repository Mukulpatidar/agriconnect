package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
/** PDF section 5: crop seasons, expenses, profit, fertilizer + treatment history. */
@Service
public class FarmService {
 private final CropSeasonRepository seasons; private final ExpenseRepository expenses;
 private final FertilizerRecordRepository fertilizers; private final CropTreatmentRepository treatments;
 private final CurrentUserService current;
 public FarmService(CropSeasonRepository s,ExpenseRepository e,FertilizerRecordRepository f,
   CropTreatmentRepository t,CurrentUserService c){
  seasons=s;expenses=e;fertilizers=f;treatments=t;current=c;}
 @Transactional public CropSeasonResponse createSeason(CropSeasonRequest r){
  User me=requireFarmer();
  CropSeason c=new CropSeason(); c.setFarmer(me);c.setCropName(r.cropName());
  c.setSeasonLabel(r.seasonLabel());c.setEstimatedRevenue(r.estimatedRevenue());
  c.setActualRevenue(r.actualRevenue());
  return CropSeasonResponse.from(seasons.save(c));}
 public List<CropSeasonResponse> mySeasons(){
  User me=requireFarmer();
  return seasons.findByFarmerIdOrderByIdDesc(me.getId())
   .stream().map(CropSeasonResponse::from).toList();}
 @Transactional public ExpenseResponse addExpense(Long seasonId,ExpenseRequest r){
  Expense e=new Expense(); e.setCropSeason(ownSeason(seasonId));e.setCategory(r.category());
  e.setAmount(r.amount());e.setExpenseDate(r.expenseDate());e.setNote(r.note());
  return ExpenseResponse.from(expenses.save(e));}
 public List<ExpenseResponse> expensesOf(Long seasonId){
  ownSeason(seasonId);
  return expenses.findByCropSeasonIdOrderByExpenseDateAsc(seasonId)
   .stream().map(ExpenseResponse::from).toList();}
 public SeasonSummary summary(Long seasonId){
  CropSeason c=ownSeason(seasonId);
  return ProfitCalculator.summarise(c,expenses.findByCropSeasonIdOrderByExpenseDateAsc(seasonId));}
 @Transactional public FertilizerResponse addFertilizer(Long seasonId,FertilizerRequest r){
  FertilizerRecord f=new FertilizerRecord(); f.setCropSeason(ownSeason(seasonId));
  f.setFertilizerName(r.fertilizerName());f.setQuantity(r.quantity());f.setCost(r.cost());
  f.setApplicationDate(r.applicationDate());f.setObservation(r.observation());
  return FertilizerResponse.from(fertilizers.save(f));}
 public List<FertilizerResponse> fertilizersOf(Long seasonId){
  ownSeason(seasonId);
  return fertilizers.findByCropSeasonId(seasonId).stream().map(FertilizerResponse::from).toList();}
 @Transactional public TreatmentResponse addTreatment(Long seasonId,TreatmentRequest r){
  CropTreatment t=new CropTreatment(); t.setCropSeason(ownSeason(seasonId));
  t.setDiseaseOrPest(r.diseaseOrPest());t.setObservedDate(r.observedDate());
  t.setTreatmentName(r.treatmentName());t.setQuantity(r.quantity());t.setCost(r.cost());
  t.setApplicationDate(r.applicationDate());t.setObservation(r.observation());t.setPhotoUrl(r.photoUrl());
  return TreatmentResponse.from(treatments.save(t));}
 public List<TreatmentResponse> treatmentsOf(Long seasonId){
  ownSeason(seasonId);
  return treatments.findByCropSeasonId(seasonId).stream().map(TreatmentResponse::from).toList();}
 public VoiceParseResponse parseVoice(VoiceParseRequest request){
  requireFarmer();
  return VoiceExpenseParser.parse(request.transcript());
 }
 private CropSeason ownSeason(Long id){
  User me=requireFarmer();
  CropSeason c=seasons.findById(id).orElseThrow(()->ApiException.notFound("Crop season not found"));
  if(!c.getFarmer().getId().equals(me.getId()))
   throw ApiException.forbidden("Farm records are private");
  return c;}
 private User requireFarmer(){
  User user=current.require();
  if(user.getRole()!=Role.FARMER)throw ApiException.forbidden("Farm records are only available to farmers");
  return user;
 }
}
