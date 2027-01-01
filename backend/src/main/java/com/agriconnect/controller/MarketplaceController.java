package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
 @PostMapping("/listings/{id}/photos") ResponseEntity<PhotoResponse> addListingPhoto(@PathVariable Long id,@Valid @RequestBody PhotoRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.addListingPhoto(id,r));}
 @PostMapping(value="/listings/{id}/photos/upload",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 ResponseEntity<PhotoResponse> uploadListingPhoto(@PathVariable Long id,@RequestParam("file") MultipartFile file){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.uploadListingPhoto(id,file));}
 @GetMapping("/listings/{id}/photos") List<PhotoResponse> listingPhotos(@PathVariable Long id){return market.listingPhotoResponses(id);}
 @DeleteMapping("/listings/{id}/photos/{photoId}") ResponseEntity<Void> deleteListingPhoto(@PathVariable Long id,@PathVariable Long photoId){
  market.deleteListingPhoto(id,photoId);return ResponseEntity.noContent().build();}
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
 @PostMapping("/requirements/{id}/photos") ResponseEntity<PhotoResponse> addRequirementPhoto(@PathVariable Long id,@Valid @RequestBody PhotoRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.addRequirementPhoto(id,r));}
 @PostMapping(value="/requirements/{id}/photos/upload",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 ResponseEntity<PhotoResponse> uploadRequirementPhoto(@PathVariable Long id,@RequestParam("file") MultipartFile file){
  return ResponseEntity.status(HttpStatus.CREATED).body(market.uploadRequirementPhoto(id,file));}
 @GetMapping("/requirements/{id}/photos") List<PhotoResponse> requirementPhotos(@PathVariable Long id){return market.requirementPhotoResponses(id);}
 @DeleteMapping("/requirements/{id}/photos/{photoId}") ResponseEntity<Void> deleteRequirementPhoto(@PathVariable Long id,@PathVariable Long photoId){
  market.deleteRequirementPhoto(id,photoId);return ResponseEntity.noContent().build();}
 @GetMapping("/matches") List<MatchResponse> matches(
   @RequestParam(required=false) Long listingId,@RequestParam(required=false) Long requirementId){
  if(listingId!=null) return market.matchesForListing(listingId);
  if(requirementId!=null) return market.matchesForRequirement(requirementId);
  throw com.agriconnect.exception.ApiException.badRequest("Pass listingId or requirementId");}
 @GetMapping("/mandi-prices") List<MandiPriceResponse> mandiPrices(
   @RequestParam(required=false) String crop,@RequestParam(required=false) String state,
   @RequestParam(required=false) String district,@RequestParam(required=false) String mandi){
  return this.mandi.prices(crop,state,district,mandi);}
 @GetMapping("/users/{id}/contact") ContactResponse contact(@PathVariable Long id){return market.contact(id);}
}
