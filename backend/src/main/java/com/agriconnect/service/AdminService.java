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
 private final AdminAuditLogRepository auditLogs;
 private final CurrentUserService current;
 public AdminService(UserRepository u,CropListingRepository l,CropRepository c,ReportRepository r,
   AdminAuditLogRepository auditLogs,CurrentUserService cur){
  users=u;listings=l;crops=c;reports=r;this.auditLogs=auditLogs;current=cur;}
 public Map<String,Long> stats(){
  return Map.of("users",users.count(),"listings",listings.count(),
   "crops",crops.count(),"openReports",
   reports.findAll().stream().filter(r->r.getStatus()==ReportStatus.OPEN).count());}
 public List<UserResponse> allUsers(){return users.findAll().stream().map(UserResponse::from).toList();}
 @Transactional public UserResponse setVerification(Long userId,VerificationStatus status){
  User u=users.findById(userId).orElseThrow(()->ApiException.notFound("User not found"));
  u.setVerificationStatus(status); User saved=users.save(u);
  recordAudit("SET_VERIFICATION","USER",saved.getId(),"status="+status);
  return UserResponse.from(saved);}
 @Transactional public void moderateListing(Long listingId,ListingStatus status){
  CropListing l=listings.findById(listingId).orElseThrow(()->ApiException.notFound("Listing not found"));
  l.setStatus(status); listings.save(l);
  recordAudit("MODERATE_LISTING","LISTING",l.getId(),"status="+status);}
 public List<CropResponse> cropCatalog(){return crops.findAllByOrderByNameAsc().stream().map(CropResponse::from).toList();}
 @Transactional public CropResponse addCrop(CropRequest r){
  Crop c=new Crop(); c.setName(r.name());c.setCategory(r.category());
  Crop saved=crops.save(c);
  recordAudit("ADD_CROP","CROP",saved.getId(),saved.getName());
  return CropResponse.from(saved);}
 @Transactional public ReportResponse createReport(ReportRequest r){
  Report rep=new Report(); rep.setReporter(current.require());rep.setTargetType(r.targetType());
  rep.setTargetId(r.targetId());rep.setReason(r.reason());
  return ReportResponse.from(reports.save(rep));}
 public List<ReportResponse> allReports(){
  return reports.findAllByOrderByIdDesc().stream().map(ReportResponse::from).toList();}
 @Transactional public ReportResponse setReportStatus(Long id,ReportStatus status){
  Report r=reports.findById(id).orElseThrow(()->ApiException.notFound("Report not found"));
  r.setStatus(status); Report saved=reports.save(r);
  recordAudit("SET_REPORT_STATUS","REPORT",saved.getId(),"status="+status);
  return ReportResponse.from(saved);}
 @Transactional(readOnly=true) public List<AdminAuditLogResponse> recentAuditLogs(){
  return auditLogs.findTop100ByOrderByCreatedAtDesc().stream().map(AdminAuditLogResponse::from).toList();}
 private void recordAudit(String action,String targetType,Long targetId,String reason){
  AdminAuditLog entry=new AdminAuditLog();
  entry.setActor(current.require());
  entry.setAction(action);
  entry.setTargetType(targetType);
  entry.setTargetId(targetId);
  entry.setReason(reason);
  auditLogs.save(entry);}
}
