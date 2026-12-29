package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
@RestController @RequestMapping("/api")
public class MarketplaceController {
 private final MarketplaceService market; private final MandiPriceProvider mandi;
 public MarketplaceController(MarketplaceService m,MandiPriceProvider mandi){market=m;this.mandi=mandi;}
 @GetMapping("/listings") Page<ListingResponse> listings(
   @RequestParam(required=false) String crop,@RequestParam(required=false) String district,
   @RequestParam(required=false) ListingStatus status,
   @RequestParam(required=false) BigDecimal minPrice,@RequestParam(required=false) BigDecimal maxPrice,
   @RequestParam(required=false) BigDecimal minQuantity,@RequestParam(required=false) BigDecimal maxQuantity,
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return market.searchListings(crop,district,status,minPrice,maxPrice,minQuantity,maxQuantity,
    PageRequest.of(page,size,Sort.by("createdAt").descending()));}
 @GetMapping("/listings/mine") Page<ListingResponse> myListings(
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return market.myListings(PageRequest.of(page,size,Sort.by("createdAt").descending()));}
 @GetMapping("/listings/{id}") ListingResponse listing(@PathVariable Long id){return market.getListing(id);}
 @PostMapping("/listings") ResponseEntity<ListingResponse> createListing(@Valid @RequestBody ListingRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.createListing(r));}
 @PutMapping("/listings/{id}") ListingResponse updateListing(@PathVariable Long id,@Valid @RequestBody ListingRequest r){
  return market.updateListing(id,r);}
 @DeleteMapping("/listings/{id}") ResponseEntity<Void> deleteListing(@PathVariable Long id){
  market.deleteListing(id);return ResponseEntity.noContent().build();}
 @PostMapping("/listings/{id}/photos") ResponseEntity<Void> addListingPhoto(@PathVariable Long id,@Valid @RequestBody PhotoRequest r){
  market.addListingPhoto(id,r);return ResponseEntity.status(HttpStatus.CREATED).build();}
 @GetMapping("/listings/{id}/photos") List<String> listingPhotos(@PathVariable Long id){return market.listingPhotoUrls(id);}
 @GetMapping("/requirements") Page<RequirementResponse> requirements(
   @RequestParam(required=false) String crop,@RequestParam(required=false) String district,
   @RequestParam(required=false) RequirementStatus status,
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return market.searchRequirements(crop,district,status,PageRequest.of(page,size,Sort.by("createdAt").descending()));}
 @GetMapping("/requirements/mine") Page<RequirementResponse> myRequirements(
   @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return market.myRequirements(PageRequest.of(page,size,Sort.by("createdAt").descending()));}
 @GetMapping("/requirements/{id}") RequirementResponse requirement(@PathVariable Long id){return market.getRequirement(id);}
 @PostMapping("/requirements") ResponseEntity<RequirementResponse> createRequirement(@Valid @RequestBody RequirementRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.createRequirement(r));}
 @PutMapping("/requirements/{id}") RequirementResponse updateRequirement(@PathVariable Long id,@Valid @RequestBody RequirementRequest r){
  return market.updateRequirement(id,r);}
 @DeleteMapping("/requirements/{id}") ResponseEntity<Void> deleteRequirement(@PathVariable Long id){
  market.deleteRequirement(id);return ResponseEntity.noContent().build();}
 @PostMapping("/requirements/{id}/photos") ResponseEntity<Void> addRequirementPhoto(@PathVariable Long id,@Valid @RequestBody PhotoRequest r){
  market.addRequirementPhoto(id,r);return ResponseEntity.status(HttpStatus.CREATED).build();}
 @GetMapping("/matches") List<MatchResponse> matches(
   @RequestParam(required=false) Long listingId,@RequestParam(required=false) Long requirementId){
  if(listingId!=null) return market.matchesForListing(listingId);
  if(requirementId!=null) return market.matchesForRequirement(requirementId);
  throw com.agriconnect.exception.ApiException.badRequest("Pass listingId or requirementId");}
 @GetMapping("/mandi-prices") List<MandiPriceResponse> mandiPrices(
   @RequestParam(required=false) String crop,@RequestParam(required=false) String district){
  return mandi.prices(crop,district);}
 @GetMapping("/users/{id}/contact") ContactResponse contact(@PathVariable Long id){return market.contact(id);}
}
