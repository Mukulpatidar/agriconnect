package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.service.AdminService;
import com.agriconnect.service.MandiPriceProvider;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api")
public class AdminController {
 private final AdminService admin; private final MandiPriceProvider mandi;
 public AdminController(AdminService a,MandiPriceProvider mandi){admin=a;this.mandi=mandi;}
 @GetMapping("/admin/stats") Map<String,Long> stats(){return admin.stats();}
 @GetMapping("/admin/users") List<UserResponse> users(){return admin.allUsers();}
 @PatchMapping("/admin/users/{id}/verification") UserResponse verification(@PathVariable Long id,@RequestParam VerificationStatus status){
  return admin.setVerification(id,status);}
 @PatchMapping("/admin/listings/{id}/status") ResponseEntity<Void> moderate(@PathVariable Long id,@RequestParam ListingStatus status){
  admin.moderateListing(id,status);return ResponseEntity.noContent().build();}
 @GetMapping("/admin/reports") List<ReportResponse> reports(){return admin.allReports();}
 @PatchMapping("/admin/reports/{id}") ReportResponse reportStatus(@PathVariable Long id,@RequestParam ReportStatus status){
  return admin.setReportStatus(id,status);}
 @GetMapping("/crops") List<CropResponse> crops(){return admin.cropCatalog();}
 @PostMapping("/admin/crops") ResponseEntity<CropResponse> addCrop(@Valid @RequestBody CropRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(admin.addCrop(r));}
 @PostMapping("/reports") ResponseEntity<ReportResponse> report(@Valid @RequestBody ReportRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(admin.createReport(r));}
 @PostMapping("/admin/mandi-prices/refresh") MandiRefreshResponse refreshMandiPrices(
   @RequestParam(required=false) String state,@RequestParam(required=false) String district,
   @RequestParam(required=false) String commodity){
  return mandi.refresh(state,district,commodity);}
 @GetMapping("/admin/audit-logs") List<AdminAuditLogResponse> auditLogs(){return admin.recentAuditLogs();}
}
