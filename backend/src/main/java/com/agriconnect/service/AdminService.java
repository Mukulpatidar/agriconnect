package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
/** PDF section 2.4: admin moderation, verification, crop catalog, reports. */
@Service
public class AdminService {
 private final UserRepository users; private final CropListingRepository listings;
 private final CropRepository crops; private final ReportRepository reports;
 private final CurrentUserService current;
 public AdminService(UserRepository u,CropListingRepository l,CropRepository c,ReportRepository r,
   CurrentUserService cur){users=u;listings=l;crops=c;reports=r;current=cur;}
 public Map<String,Long> stats(){
  return Map.of("users",users.count(),"listings",listings.count(),
   "crops",crops.count(),"openReports",
   reports.findAll().stream().filter(r->r.getStatus()==ReportStatus.OPEN).count());}
 public List<UserResponse> allUsers(){return users.findAll().stream().map(UserResponse::from).toList();}
 @Transactional public UserResponse setVerification(Long userId,VerificationStatus status){
  User u=users.findById(userId).orElseThrow(()->ApiException.notFound("User not found"));
  u.setVerificationStatus(status); return UserResponse.from(users.save(u));}
 @Transactional public void moderateListing(Long listingId,ListingStatus status){
  CropListing l=listings.findById(listingId).orElseThrow(()->ApiException.notFound("Listing not found"));
  l.setStatus(status); listings.save(l);}
 public List<CropResponse> cropCatalog(){return crops.findAllByOrderByNameAsc().stream().map(CropResponse::from).toList();}
 @Transactional public CropResponse addCrop(CropRequest r){
  Crop c=new Crop(); c.setName(r.name());c.setCategory(r.category());
  return CropResponse.from(crops.save(c));}
 @Transactional public ReportResponse createReport(ReportRequest r){
  Report rep=new Report(); rep.setReporter(current.require());rep.setTargetType(r.targetType());
  rep.setTargetId(r.targetId());rep.setReason(r.reason());
  return ReportResponse.from(reports.save(rep));}
 public List<ReportResponse> allReports(){
  return reports.findAllByOrderByIdDesc().stream().map(ReportResponse::from).toList();}
 @Transactional public ReportResponse setReportStatus(Long id,ReportStatus status){
  Report r=reports.findById(id).orElseThrow(()->ApiException.notFound("Report not found"));
  r.setStatus(status); return ReportResponse.from(reports.save(r));}
}
