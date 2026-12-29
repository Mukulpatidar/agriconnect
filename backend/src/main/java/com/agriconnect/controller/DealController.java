package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.service.DealService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api")
public class DealController {
 private final DealService deals;
 public DealController(DealService d){deals=d;}
 @PostMapping("/deals") ResponseEntity<DealResponse> create(@Valid @RequestBody DealRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(deals.createDeal(r));}
 @GetMapping("/deals/mine") List<DealResponse> mine(){return deals.myDeals();}
 @PatchMapping("/deals/{id}/payment-status") DealResponse paymentStatus(@PathVariable Long id,@Valid @RequestBody PaymentStatusRequest r){
  return deals.updatePaymentStatus(id,r);}
 @PostMapping("/deals/{id}/payments") ResponseEntity<DealPaymentResponse> addPayment(@PathVariable Long id,@Valid @RequestBody DealPaymentRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(deals.addPayment(id,r));}
 @GetMapping("/deals/{id}/payments") List<DealPaymentResponse> payments(@PathVariable Long id){return deals.paymentsOf(id);}
 @PostMapping("/offers") ResponseEntity<OfferResponse> createOffer(@Valid @RequestBody OfferRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(deals.createOffer(r));}
 @GetMapping("/offers/mine") List<OfferResponse> myOffers(){return deals.myOffers();}
 @PostMapping("/offers/{id}/counter") OfferResponse counter(@PathVariable Long id,@Valid @RequestBody CounterOfferRequest r){
  return deals.counterOffer(id,r);}
 @PostMapping("/offers/{id}/accept") OfferResponse accept(@PathVariable Long id){return deals.respondOffer(id,true);}
 @PostMapping("/offers/{id}/reject") OfferResponse reject(@PathVariable Long id){return deals.respondOffer(id,false);}
 @PostMapping("/connections") ResponseEntity<ConnectionResponse> save(@Valid @RequestBody ConnectionRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(deals.saveConnection(r));}
 @GetMapping("/connections/mine") List<ConnectionResponse> connections(){return deals.myConnections();}
 @DeleteMapping("/connections/{id}") ResponseEntity<Void> remove(@PathVariable Long id){
  deals.removeConnection(id);return ResponseEntity.noContent().build();}
 @GetMapping("/history/mine") HistoryResponse history(){return deals.myHistory();}
}
