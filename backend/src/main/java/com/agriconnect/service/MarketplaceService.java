package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
@Service
public class MarketplaceService {
 private static final int MAX_PHOTOS_PER_RECORD = 5;
 private final CropListingRepository listings; private final BuyerRequirementRepository requirements;
 private final ListingPhotoRepository listingPhotos; private final RequirementPhotoRepository requirementPhotos;
 private final UserRepository users; private final CurrentUserService current; private final FileStorageService storage;
 public MarketplaceService(CropListingRepository l,BuyerRequirementRepository r,ListingPhotoRepository lp,
   RequirementPhotoRepository rp,UserRepository u,CurrentUserService c,FileStorageService storage){
  listings=l;requirements=r;listingPhotos=lp;requirementPhotos=rp;users=u;current=c;this.storage=storage;}
 // ---- listings ----
 @Transactional(readOnly=true) public Page<ListingResponse> searchListings(String crop,String district,ListingStatus status,
   BigDecimal minPrice,BigDecimal maxPrice,BigDecimal minQuantity,BigDecimal maxQuantity,Pageable p){
  Page<CropListing> page=listings.search(crop==null?"":crop,district==null?"":district,
   status==null?ListingStatus.AVAILABLE:status,minPrice,maxPrice,minQuantity,maxQuantity,p);
  return mapListingsWithPhotos(page);}
 @Transactional(readOnly=true) public Page<ListingResponse> myListings(Pageable pageable){
  User me=current.require();
  if(me.getRole()!=Role.FARMER)
   throw ApiException.forbidden("Only farmers can view their listings");
  return mapListingsWithPhotos(listings.findByFarmer_Id(me.getId(),pageable));}
 @Transactional(readOnly=true) public ListingResponse getListing(Long id){
  CropListing l=findListing(id);
  return ListingResponse.from(l,listingPhotoResponses(id));}
 @Transactional public ListingResponse createListing(ListingRequest r){
  User farmer=current.require();
  if(farmer.getRole()!=Role.FARMER)
   throw ApiException.forbidden("Only farmers can create crop listings");
  CropListing l=new CropListing(); apply(l,r); l.setFarmer(farmer);
  return ListingResponse.from(listings.save(l));}
 @Transactional public ListingResponse updateListing(Long id,ListingRequest r){
  CropListing l=findListing(id); requireOwnerOrAdmin(l.getFarmer()); apply(l,r);
  return ListingResponse.from(listings.save(l),listingPhotoResponses(id));}
 @Transactional public void deleteListing(Long id){
  CropListing l=findListing(id); requireOwnerOrAdmin(l.getFarmer());
  List<ListingPhoto> existing=listingPhotos.findByListingId(id);
  listingPhotos.deleteAll(existing);
  listings.delete(l);
  existing.forEach(p->storage.delete(p.getPhotoUrl()));}
 @Transactional public PhotoResponse addListingPhoto(Long id,PhotoRequest r){
  CropListing l=findListing(id); requireOwnerOrAdmin(l.getFarmer());
  ensureListingPhotoLimit(id);
  ListingPhoto p=new ListingPhoto(); p.setListing(l); p.setPhotoUrl(r.photoUrl());
  return PhotoResponse.from(listingPhotos.save(p));}
 @Transactional public PhotoResponse uploadListingPhoto(Long id,MultipartFile file){
  CropListing l=findListing(id); requireOwnerOrAdmin(l.getFarmer());
  ensureListingPhotoLimit(id);
  String storedUrl=storage.store(file,"listings");
  try {
   ListingPhoto p=new ListingPhoto(); p.setListing(l); p.setPhotoUrl(storedUrl);
   return PhotoResponse.from(listingPhotos.save(p));
  } catch (RuntimeException e) {
   storage.delete(storedUrl);
   throw e;
  }}
 @Transactional(readOnly=true) public List<PhotoResponse> listingPhotoResponses(Long id){
  return listingPhotos.findByListingId(id).stream().map(PhotoResponse::from).toList();}
 @Transactional public void deleteListingPhoto(Long id,Long photoId){
  CropListing l=findListing(id); requireOwnerOrAdmin(l.getFarmer());
  ListingPhoto p=listingPhotos.findById(photoId)
   .orElseThrow(()->ApiException.notFound("Photo not found"));
  if(!p.getListing().getId().equals(id))
   throw ApiException.notFound("Photo not found for this listing");
  String url=p.getPhotoUrl();
  listingPhotos.delete(p);
  storage.delete(url);}
 private void ensureListingPhotoLimit(Long id){
  if(listingPhotos.countByListingId(id)>=MAX_PHOTOS_PER_RECORD)
   throw ApiException.badRequest("Maximum 5 photos allowed per listing. / प्रति सूची अधिकतम 5 फ़ोटो की अनुमति है।");}
 private Page<ListingResponse> mapListingsWithPhotos(Page<CropListing> page){
  List<Long> ids=page.getContent().stream().map(CropListing::getId).toList();
  Map<Long,List<PhotoResponse>> byListing=ids.isEmpty()?Map.of():
   listingPhotos.findByListingIdIn(ids).stream().collect(
    Collectors.groupingBy(p->p.getListing().getId(),Collectors.mapping(PhotoResponse::from,Collectors.toList())));
  return page.map(l->ListingResponse.from(l,byListing.getOrDefault(l.getId(),List.of())));}
 private void apply(CropListing l,ListingRequest r){
  l.setCropName(r.cropName());l.setQuantityQuintals(r.quantityQuintals());
  l.setExpectedPricePerQuintal(r.expectedPricePerQuintal());l.setQualityNotes(r.qualityNotes());
  l.setMoisturePercent(r.moisturePercent());l.setDistrict(r.district());l.setVillage(r.village());
  l.setAvailableFrom(r.availableFrom()); if(r.status()!=null)l.setStatus(r.status());}
 public CropListing findListing(Long id){
  return listings.findById(id).orElseThrow(()->ApiException.notFound("Listing not found"));}
 // ---- requirements ----
 @Transactional(readOnly=true) public Page<RequirementResponse> searchRequirements(String crop,String district,RequirementStatus status,Pageable p){
  Page<BuyerRequirement> page=requirements.findByCropNameContainingIgnoreCaseAndDeliveryDistrictContainingIgnoreCaseAndStatus(
   crop==null?"":crop,district==null?"":district,status==null?RequirementStatus.OPEN:status,p);
  return mapRequirementsWithPhotos(page);}
 @Transactional(readOnly=true) public Page<RequirementResponse> myRequirements(Pageable pageable){
  User me=current.require();
  if(me.getRole()!=Role.BUYER)
   throw ApiException.forbidden("Only buyers can view their requirements");
  return mapRequirementsWithPhotos(requirements.findByBuyer_Id(me.getId(),pageable));}
 @Transactional(readOnly=true) public RequirementResponse getRequirement(Long id){
  BuyerRequirement q=findRequirement(id);
  return RequirementResponse.from(q,requirementPhotoResponses(id));}
 @Transactional public RequirementResponse createRequirement(RequirementRequest r){
  User buyer=current.require();
  if(buyer.getRole()!=Role.BUYER)
   throw ApiException.forbidden("Only buyers can post purchase requirements");
  BuyerRequirement q=new BuyerRequirement(); apply(q,r); q.setBuyer(buyer);
  return RequirementResponse.from(requirements.save(q));}
 @Transactional public RequirementResponse updateRequirement(Long id,RequirementRequest r){
  BuyerRequirement q=findRequirement(id); requireOwnerOrAdmin(q.getBuyer()); apply(q,r);
  return RequirementResponse.from(requirements.save(q),requirementPhotoResponses(id));}
 @Transactional public void deleteRequirement(Long id){
  BuyerRequirement q=findRequirement(id); requireOwnerOrAdmin(q.getBuyer());
  List<RequirementPhoto> existing=requirementPhotos.findByRequirementId(id);
  requirementPhotos.deleteAll(existing);
  requirements.delete(q);
  existing.forEach(p->storage.delete(p.getPhotoUrl()));}
 @Transactional public PhotoResponse addRequirementPhoto(Long id,PhotoRequest r){
  BuyerRequirement q=findRequirement(id); requireOwnerOrAdmin(q.getBuyer());
  ensureRequirementPhotoLimit(id);
  RequirementPhoto p=new RequirementPhoto(); p.setRequirement(q); p.setPhotoUrl(r.photoUrl());
  return PhotoResponse.from(requirementPhotos.save(p));}
 @Transactional public PhotoResponse uploadRequirementPhoto(Long id,MultipartFile file){
  BuyerRequirement q=findRequirement(id); requireOwnerOrAdmin(q.getBuyer());
  ensureRequirementPhotoLimit(id);
  String storedUrl=storage.store(file,"requirements");
  try {
   RequirementPhoto p=new RequirementPhoto(); p.setRequirement(q); p.setPhotoUrl(storedUrl);
   return PhotoResponse.from(requirementPhotos.save(p));
  } catch (RuntimeException e) {
   storage.delete(storedUrl);
   throw e;
  }}
 @Transactional(readOnly=true) public List<PhotoResponse> requirementPhotoResponses(Long id){
  return requirementPhotos.findByRequirementId(id).stream().map(PhotoResponse::from).toList();}
 @Transactional public void deleteRequirementPhoto(Long id,Long photoId){
  BuyerRequirement q=findRequirement(id); requireOwnerOrAdmin(q.getBuyer());
  RequirementPhoto p=requirementPhotos.findById(photoId)
   .orElseThrow(()->ApiException.notFound("Photo not found"));
  if(!p.getRequirement().getId().equals(id))
   throw ApiException.notFound("Photo not found for this requirement");
  String url=p.getPhotoUrl();
  requirementPhotos.delete(p);
  storage.delete(url);}
 private void ensureRequirementPhotoLimit(Long id){
  if(requirementPhotos.countByRequirementId(id)>=MAX_PHOTOS_PER_RECORD)
   throw ApiException.badRequest("Maximum 5 photos allowed per requirement. / प्रति मांग अधिकतम 5 फ़ोटो की अनुमति है।");}
 private Page<RequirementResponse> mapRequirementsWithPhotos(Page<BuyerRequirement> page){
  List<Long> ids=page.getContent().stream().map(BuyerRequirement::getId).toList();
  Map<Long,List<PhotoResponse>> byReq=ids.isEmpty()?Map.of():
   requirementPhotos.findByRequirementIdIn(ids).stream().collect(
    Collectors.groupingBy(p->p.getRequirement().getId(),Collectors.mapping(PhotoResponse::from,Collectors.toList())));
  return page.map(q->RequirementResponse.from(q,byReq.getOrDefault(q.getId(),List.of())));}
 private void apply(BuyerRequirement q,RequirementRequest r){
  q.setCropName(r.cropName());q.setRequiredQuantityQuintals(r.requiredQuantityQuintals());
  q.setTargetPricePerQuintal(r.targetPricePerQuintal());q.setQualityNotes(r.qualityNotes());
  q.setMaxMoisturePercent(r.maxMoisturePercent());q.setDeliveryDistrict(r.deliveryDistrict());
  q.setRequiredBy(r.requiredBy()); if(r.status()!=null)q.setStatus(r.status());}
 public BuyerRequirement findRequirement(Long id){
  return requirements.findById(id).orElseThrow(()->ApiException.notFound("Requirement not found"));}
 // ---- matching (PDF 3.3) ----
 public List<MatchResponse> matchesForListing(Long listingId){
  CropListing l=findListing(listingId);
  User me=current.require();
  if(me.getRole()!=Role.FARMER||!l.getFarmer().getId().equals(me.getId()))
   throw ApiException.forbidden("Only the listing's farmer can view its matches");
  return requirements.findByStatusAndCropNameIgnoreCase(RequirementStatus.OPEN,l.getCropName()).stream()
   .map(r->{var s=MatchingScorer.score(l,r);
     return new MatchResponse(l.getId(),r.getId(),l.getCropName(),s.score(),s.reasons());})
   .filter(m->m.score()>0).sorted((a,b)->Integer.compare(b.score(),a.score())).toList();}
 public List<MatchResponse> matchesForRequirement(Long requirementId){
  BuyerRequirement r=findRequirement(requirementId);
  User me=current.require();
  if(me.getRole()!=Role.BUYER||!r.getBuyer().getId().equals(me.getId()))
   throw ApiException.forbidden("Only the requirement's buyer can view its matches");
  return listings.findByStatusAndCropNameIgnoreCase(ListingStatus.AVAILABLE,r.getCropName()).stream()
   .map(l->{var s=MatchingScorer.score(l,r);
     return new MatchResponse(l.getId(),r.getId(),l.getCropName(),s.score(),s.reasons());})
   .filter(m->m.score()>0).sorted((a,b)->Integer.compare(b.score(),a.score())).toList();}
 // ---- direct contact (PDF 3.5) ----
 public ContactResponse contact(Long userId){
  User target=users.findById(userId).orElseThrow(()->ApiException.notFound("User not found"));
  if(target.getContactVisibility()==ContactVisibility.HIDDEN)
   throw ApiException.forbidden("This user has hidden contact details");
  if(target.getContactVisibility()==ContactVisibility.ON_CONTACT) current.require(); // login needed to reveal
  return new ContactResponse(target.getId(),target.getName(),target.getMobile(),
   "https://wa.me/91"+target.getMobile(),
   "Platform only facilitates contact; it does not guarantee quality, payment or completion");}
 private void requireOwnerOrAdmin(User owner){
  User me=current.require();
  if(!me.getId().equals(owner.getId())&&me.getRole()!=Role.ADMIN)
   throw ApiException.forbidden("You can only modify your own records");}
}
