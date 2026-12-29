package com.agriconnect.controller;

import com.agriconnect.dto.Dtos.*;
import com.agriconnect.service.FarmService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/farm")
public class FarmController {
 private final FarmService farm;

 public FarmController(FarmService farm){
  this.farm=farm;
 }

 @PostMapping("/crop-seasons")
 public ResponseEntity<CropSeasonResponse> createSeason(@Valid @RequestBody CropSeasonRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.createSeason(request));
 }

 @GetMapping("/crop-seasons/mine")
 public List<CropSeasonResponse> mySeasons(){
  return farm.mySeasons();
 }

 @GetMapping("/crop-seasons/{seasonId}")
 public CropSeasonResponse season(@PathVariable Long seasonId){
  return farm.season(seasonId);
 }

 @PostMapping("/crop-seasons/{seasonId}/expenses")
 public ResponseEntity<ExpenseResponse> addExpense(@PathVariable Long seasonId,@Valid @RequestBody ExpenseRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addExpense(seasonId,request));
 }

 @GetMapping("/crop-seasons/{seasonId}/expenses")
 public List<ExpenseResponse> expenses(@PathVariable Long seasonId){
  return farm.expensesOf(seasonId);
 }

 @PutMapping("/crop-seasons/{seasonId}/expenses/{expenseId}")
 public ExpenseResponse updateExpense(@PathVariable Long seasonId,@PathVariable Long expenseId,
   @Valid @RequestBody ExpenseRequest request){
  return farm.updateExpense(seasonId,expenseId,request);
 }

 @DeleteMapping("/crop-seasons/{seasonId}/expenses/{expenseId}")
 public ResponseEntity<Void> deleteExpense(@PathVariable Long seasonId,@PathVariable Long expenseId){
  farm.deleteExpense(seasonId,expenseId);
  return ResponseEntity.noContent().build();
 }

 @PostMapping("/crop-seasons/{seasonId}/sales")
 public ResponseEntity<HarvestSaleResponse> addSale(@PathVariable Long seasonId,
   @Valid @RequestBody HarvestSaleRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addSale(seasonId,request));
 }

 @GetMapping("/crop-seasons/{seasonId}/sales")
 public List<HarvestSaleResponse> sales(@PathVariable Long seasonId){
  return farm.salesOf(seasonId);
 }

 @GetMapping("/crop-seasons/{seasonId}/summary")
 public SeasonSummary summary(@PathVariable Long seasonId){
  return farm.summary(seasonId);
 }

 @GetMapping("/summary")
 public FarmSummary overallSummary(){
  return farm.overallSummary();
 }

 @PostMapping("/crop-seasons/{seasonId}/fertilizers")
 public ResponseEntity<FertilizerResponse> addFertilizer(@PathVariable Long seasonId,
   @Valid @RequestBody FertilizerRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addFertilizer(seasonId,request));
 }

 @GetMapping("/crop-seasons/{seasonId}/fertilizers")
 public List<FertilizerResponse> fertilizers(@PathVariable Long seasonId){
  return farm.fertilizersOf(seasonId);
 }

 @PostMapping("/crop-seasons/{seasonId}/treatments")
 public ResponseEntity<TreatmentResponse> addTreatment(@PathVariable Long seasonId,
   @Valid @RequestBody TreatmentRequest request){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addTreatment(seasonId,request));
 }

 @GetMapping("/crop-seasons/{seasonId}/treatments")
 public List<TreatmentResponse> treatments(@PathVariable Long seasonId){
  return farm.treatmentsOf(seasonId);
 }

 @PostMapping("/voice-expense/parse")
 public VoiceParseResponse parseVoice(@Valid @RequestBody VoiceParseRequest request){
  return farm.parseVoice(request);
 }
}
