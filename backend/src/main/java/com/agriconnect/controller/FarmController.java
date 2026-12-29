package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/farm")
public class FarmController {
 private final FarmService farm;
 public FarmController(FarmService f){farm=f;}
 @PostMapping("/crop-seasons") ResponseEntity<CropSeasonResponse> create(@Valid @RequestBody CropSeasonRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.createSeason(r));}
 @GetMapping("/crop-seasons/mine") List<CropSeasonResponse> mine(){return farm.mySeasons();}
 @PostMapping("/crop-seasons/{id}/expenses") ResponseEntity<ExpenseResponse> addExpense(@PathVariable Long id,@Valid @RequestBody ExpenseRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addExpense(id,r));}
 @GetMapping("/crop-seasons/{id}/expenses") List<ExpenseResponse> expenses(@PathVariable Long id){return farm.expensesOf(id);}
 @GetMapping("/crop-seasons/{id}/summary") SeasonSummary summary(@PathVariable Long id){return farm.summary(id);}
 @PostMapping("/crop-seasons/{id}/fertilizers") ResponseEntity<FertilizerResponse> addFertilizer(@PathVariable Long id,@Valid @RequestBody FertilizerRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addFertilizer(id,r));}
 @GetMapping("/crop-seasons/{id}/fertilizers") List<FertilizerResponse> fertilizers(@PathVariable Long id){return farm.fertilizersOf(id);}
 @PostMapping("/crop-seasons/{id}/treatments") ResponseEntity<TreatmentResponse> addTreatment(@PathVariable Long id,@Valid @RequestBody TreatmentRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(farm.addTreatment(id,r));}
 @GetMapping("/crop-seasons/{id}/treatments") List<TreatmentResponse> treatments(@PathVariable Long id){return farm.treatmentsOf(id);}
 /** Voice expense entry (PDF 5.3): parse only, farmer confirms before saving via expenses endpoint. */
 @PostMapping("/voice-expense/parse") VoiceParseResponse parseVoice(@Valid @RequestBody VoiceParseRequest r){
  return VoiceExpenseParser.parse(r.transcript());}
}
