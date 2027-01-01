package com.agriconnect.dto;
import com.agriconnect.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
public final class Dtos {
 private Dtos(){}
 public record RegisterRequest(@NotBlank String name,@Email @NotBlank String email,
   @Size(min=8,message="password must be at least 8 characters") String password,
   @Pattern(regexp="^[6-9]\\d{9}$",message="enter a valid 10-digit Indian mobile number") String mobile,
   @NotNull Role role,@NotBlank String district,String village,String preferredLanguage,String businessName,String businessLocation,String cropsPurchased,String serviceAreas){}
 public record LoginRequest(@Email @NotBlank String email,@NotBlank String password){}
 public record AuthResponse(String token,String email,String name,Role role){}
 public record UserResponse(Long id,String name,String email,String mobile,Role role,String district,String village,
   String state,String preferredLanguage,String businessName,String businessLocation,String cropsPurchased,
   String serviceAreas,String vehicleTypes,boolean phoneVerified,VerificationStatus verificationStatus,
   ContactVisibility contactVisibility,boolean contactSharing){
   public static UserResponse from(User u){return new UserResponse(u.getId(),u.getName(),u.getEmail(),u.getMobile(),
    u.getRole(),u.getDistrict(),u.getVillage(),u.getState(),u.getPreferredLanguage(),u.getBusinessName(),
    u.getBusinessLocation(),u.getCropsPurchased(),u.getServiceAreas(),u.getVehicleTypes(),u.getPhoneVerified(),
    u.getVerificationStatus(),u.getContactVisibility(),u.getContactVisibility()!=ContactVisibility.HIDDEN);}}
 public record ProfileUpdateRequest(@NotBlank @Size(max=255) String name,
   @NotBlank @Pattern(regexp="^[6-9]\\d{9}$",message="enter a valid 10-digit Indian mobile number") String mobile,
   @Size(max=255) String village,@NotBlank @Size(max=255) String district,@Size(max=120) String state,
   @NotBlank @Size(max=50) String preferredLanguage,@NotNull Boolean contactSharing,
   @Size(max=255) String businessName,@Size(max=255) String businessLocation,
   @Size(max=500) String cropsPurchased,@Size(max=500) String serviceAreas,@Size(max=500) String vehicleTypes){}
 public record PasswordChangeRequest(@NotBlank String currentPassword,
   @NotBlank @Size(min=8,message="new password must be at least 8 characters") String newPassword){}
 public record ListingRequest(@NotBlank String cropName,@Positive BigDecimal quantityQuintals,
   @PositiveOrZero BigDecimal expectedPricePerQuintal,String qualityNotes,
   @DecimalMin("0") @DecimalMax("100") BigDecimal moisturePercent,@NotBlank String district,
   String village,LocalDate availableFrom,ListingStatus status){}
 public record PhotoResponse(Long id,String photoUrl){
   public static PhotoResponse from(ListingPhoto p){return new PhotoResponse(p.getId(),p.getPhotoUrl());}
   public static PhotoResponse from(RequirementPhoto p){return new PhotoResponse(p.getId(),p.getPhotoUrl());}}
 public record ListingResponse(Long id,Long farmerId,String farmerName,String cropName,BigDecimal quantityQuintals,
   BigDecimal expectedPricePerQuintal,String qualityNotes,BigDecimal moisturePercent,String district,String village,
   LocalDate availableFrom,ListingStatus status,List<PhotoResponse> photos){
   public static ListingResponse from(CropListing l){return from(l,List.of());}
   public static ListingResponse from(CropListing l,List<PhotoResponse> photos){return new ListingResponse(l.getId(),l.getFarmer().getId(),l.getFarmer().getName(),l.getCropName(),l.getQuantityQuintals(),l.getExpectedPricePerQuintal(),l.getQualityNotes(),l.getMoisturePercent(),l.getDistrict(),l.getVillage(),l.getAvailableFrom(),l.getStatus(),photos==null?List.of():photos);}}
 public record RequirementRequest(@NotBlank String cropName,@Positive BigDecimal requiredQuantityQuintals,
   @PositiveOrZero BigDecimal targetPricePerQuintal,String qualityNotes,
   @DecimalMin("0") @DecimalMax("100") BigDecimal maxMoisturePercent,@NotBlank String deliveryDistrict,
   LocalDate requiredBy,RequirementStatus status){}
 public record RequirementResponse(Long id,Long buyerId,String buyerName,String cropName,BigDecimal requiredQuantityQuintals,
   BigDecimal targetPricePerQuintal,String qualityNotes,BigDecimal maxMoisturePercent,String deliveryDistrict,
   LocalDate requiredBy,RequirementStatus status,List<PhotoResponse> photos){
   public static RequirementResponse from(BuyerRequirement r){return from(r,List.of());}
   public static RequirementResponse from(BuyerRequirement r,List<PhotoResponse> photos){return new RequirementResponse(r.getId(),r.getBuyer().getId(),r.getBuyer().getName(),r.getCropName(),r.getRequiredQuantityQuintals(),r.getTargetPricePerQuintal(),r.getQualityNotes(),r.getMaxMoisturePercent(),r.getDeliveryDistrict(),r.getRequiredBy(),r.getStatus(),photos==null?List.of():photos);}}
 public record MandiPriceResponse(Long id,String cropName,String commodityName,String variety,String grade,
   String mandiName,String district,String state,LocalDate priceDate,
   BigDecimal minPricePerQuintal,BigDecimal maxPricePerQuintal,BigDecimal modalPricePerQuintal,
   String source,boolean sample,boolean stale,LocalDateTime fetchedAt){
   public static MandiPriceResponse from(MandiPrice m){
     boolean isSample = m.isSample() || (m.getSource()!=null && m.getSource().toUpperCase().startsWith("SAMPLE"));
     boolean isStale = m.getPriceDate()!=null && m.getPriceDate().isBefore(LocalDate.now(ZoneId.of("Asia/Kolkata")));
     return new MandiPriceResponse(m.getId(),m.getCropName(),m.getCommodityName(),m.getVariety(),m.getGrade(),
       m.getMandiName(),m.getDistrict(),m.getState(),m.getPriceDate(),
       m.getMinPricePerQuintal(),m.getMaxPricePerQuintal(),m.getModalPricePerQuintal(),
       m.getSource(),isSample,isStale,m.getFetchedAt());}}
 public record MandiRefreshResponse(int fetchedCount,int upsertedCount,int pagesFetched,Integer totalAvailable,
   int deletedOutOfScopeCount,LocalDate latestPriceDate,String source,boolean usedFallback,boolean success,String message){}
 public record MatchResponse(Long listingId,Long requirementId,String cropName,int score,List<String> reasons){}
 public record DealRequest(@NotNull Long farmerId,@NotNull Long buyerId,@NotBlank @Size(max=120) String cropName,
   @NotNull @Positive BigDecimal quantityQuintals,@NotNull @Positive BigDecimal agreedPricePerQuintal,
   @Size(max=500) String qualityNotes,@DecimalMin("0") @DecimalMax("100") BigDecimal moisturePercent,
   @Size(max=300) String deliveryLocation,LocalDate expectedDeliveryDate,LocalDate paymentDueDate,
   @Size(max=500) String paymentTerms){}
 public record DealFromOfferRequest(@Size(max=500) String qualityNotes,
   @DecimalMin("0") @DecimalMax("100") BigDecimal moisturePercent,@Size(max=300) String deliveryLocation,
   LocalDate expectedDeliveryDate,LocalDate paymentDueDate,@Size(max=500) String paymentTerms){}
 public record DealStatusRequest(@NotNull DealStatus status){}
 public record DealResponse(Long id,Long farmerId,String farmerName,Long buyerId,String buyerName,String cropName,
   BigDecimal quantityQuintals,BigDecimal agreedPricePerQuintal,BigDecimal totalAmount,String qualityNotes,
   BigDecimal moisturePercent,String deliveryLocation,LocalDate expectedDeliveryDate,LocalDate paymentDueDate,
   String paymentTerms,boolean farmerConfirmed,boolean buyerConfirmed,Long acceptedOfferId,DealStatus status,
   PaymentStatus paymentStatus){
   public static DealResponse from(Deal d){return new DealResponse(d.getId(),d.getFarmer().getId(),d.getFarmer().getName(),
    d.getBuyer().getId(),d.getBuyer().getName(),d.getCropName(),d.getQuantityQuintals(),d.getAgreedPricePerQuintal(),
    d.getQuantityQuintals().multiply(d.getAgreedPricePerQuintal()),d.getQualityNotes(),d.getMoisturePercent(),
    d.getDeliveryLocation(),d.getExpectedDeliveryDate(),d.getPaymentDueDate(),d.getPaymentTerms(),
    d.isFarmerConfirmed(),d.isBuyerConfirmed(),d.getAcceptedOffer()==null?null:d.getAcceptedOffer().getId(),
    d.getStatus(),d.getPaymentStatus());}}
 public record CropSeasonRequest(@NotBlank @Size(max=120) String cropName,
   @NotBlank @Size(max=120) String seasonLabel,@NotNull @Min(1900) @Max(2200) Integer seasonYear,
   @NotNull LocalDate sowingDate,@NotNull @Positive BigDecimal landSize,@NotNull LandUnit landUnit,
   @PositiveOrZero BigDecimal estimatedRevenue){}
 public record CropSeasonResponse(Long id,String cropName,String seasonLabel,Integer seasonYear,
   LocalDate sowingDate,BigDecimal landSize,LandUnit landUnit,BigDecimal estimatedRevenue,BigDecimal actualRevenue){
   public static CropSeasonResponse from(CropSeason c){return new CropSeasonResponse(c.getId(),c.getCropName(),
    c.getSeasonLabel(),c.getSeasonYear(),c.getSowingDate(),c.getLandSize(),c.getLandUnit(),
    c.getEstimatedRevenue(),c.getActualRevenue());}}
 public record ExpenseRequest(@NotNull ExpenseCategory category,@NotNull @Positive BigDecimal amount,
   @NotNull LocalDate expenseDate,@Size(max=500) String note){}
 public record ExpenseResponse(Long id,ExpenseCategory category,BigDecimal amount,LocalDate expenseDate,String note){
   public static ExpenseResponse from(Expense e){return new ExpenseResponse(e.getId(),e.getCategory(),e.getAmount(),e.getExpenseDate(),e.getNote());}}
 public record HarvestSaleRequest(@NotNull @Positive BigDecimal quantitySoldQuintals,
   @NotNull @Positive BigDecimal pricePerQuintal,@NotNull LocalDate saleDate,@Size(max=500) String buyerNote){}
 public record HarvestSaleResponse(Long id,BigDecimal quantitySoldQuintals,BigDecimal pricePerQuintal,
   BigDecimal income,LocalDate saleDate,String buyerNote){
   public static HarvestSaleResponse from(HarvestSale s){return new HarvestSaleResponse(s.getId(),
    s.getQuantitySoldQuintals(),s.getPricePerQuintal(),s.getQuantitySoldQuintals().multiply(s.getPricePerQuintal()),
    s.getSaleDate(),s.getBuyerNote());}}
 public record SeasonSummary(Long cropSeasonId,String cropName,String seasonLabel,Integer seasonYear,
   BigDecimal totalExpenses,Map<ExpenseCategory,BigDecimal> expensesByCategory,
   BigDecimal estimatedRevenue,BigDecimal actualRevenue,BigDecimal netResult,boolean complete,
   String incompletenessReason){}
 public record FarmSummary(BigDecimal totalExpenses,BigDecimal estimatedRevenue,BigDecimal actualRevenue,
   BigDecimal netResult,boolean complete,List<SeasonSummary> seasons){}

 public record PhotoRequest(@NotBlank String photoUrl){}
 public record ContactResponse(Long userId,String name,String mobile,String whatsappLink,String note){}
 public record OfferRequest(@NotNull Long toUserId,@NotBlank @Size(max=120) String cropName,
   @Positive BigDecimal quantityQuintals,@Positive BigDecimal pricePerQuintal,
   @Size(max=500) String message,Long listingId,Long requirementId){}
 public record OfferResponse(Long id,Long fromUserId,String fromName,Long toUserId,String toName,String cropName,
   BigDecimal quantityQuintals,BigDecimal pricePerQuintal,String message,Long parentOfferId,Long listingId,
   Long requirementId,OfferStatus status){
   public static OfferResponse from(Offer o){return new OfferResponse(o.getId(),o.getFromUser().getId(),o.getFromUser().getName(),o.getToUser().getId(),o.getToUser().getName(),o.getCropName(),o.getQuantityQuintals(),o.getPricePerQuintal(),o.getMessage(),o.getParentOffer()==null?null:o.getParentOffer().getId(),o.getListing()==null?null:o.getListing().getId(),o.getRequirement()==null?null:o.getRequirement().getId(),o.getStatus());}}
 public record CounterOfferRequest(@NotNull @Positive BigDecimal pricePerQuintal,
   @Positive BigDecimal quantityQuintals,@Size(max=500) String message){}
 public record DealPaymentRequest(@NotNull @Positive BigDecimal amount,@NotNull LocalDate paymentDate,
   @Size(max=100) String method,@Size(max=500) String note){}
 public record DealPaymentResponse(Long id,BigDecimal amount,LocalDate paymentDate,String method,String note){
   public static DealPaymentResponse from(DealPayment p){return new DealPaymentResponse(p.getId(),p.getAmount(),p.getPaymentDate(),p.getMethod(),p.getNote());}}
 public record ConnectionRequest(@NotNull Long connectionUserId,@Size(max=500) String note){}
 public record ConnectionResponse(Long id,Long connectionUserId,String connectionName,Role connectionRole,String district,String note){}
 public record FertilizerRequest(@NotBlank @Size(max=200) String fertilizerName,@Size(max=100) String quantity,
   @PositiveOrZero BigDecimal cost,@NotNull LocalDate applicationDate,@Size(max=500) String observation){}
 public record FertilizerResponse(Long id,String fertilizerName,String quantity,BigDecimal cost,LocalDate applicationDate,String observation){
   public static FertilizerResponse from(FertilizerRecord f){return new FertilizerResponse(f.getId(),f.getFertilizerName(),f.getQuantity(),f.getCost(),f.getApplicationDate(),f.getObservation());}}
 public record TreatmentRequest(@NotBlank @Size(max=200) String diseaseOrPest,LocalDate observedDate,
   @Size(max=200) String treatmentName,@Size(max=100) String quantity,@PositiveOrZero BigDecimal cost,
   @NotNull LocalDate applicationDate,@Size(max=500) String observation,@Size(max=1000) String photoUrl){}
 public record TreatmentResponse(Long id,String diseaseOrPest,LocalDate observedDate,String treatmentName,String quantity,BigDecimal cost,LocalDate applicationDate,String observation,String photoUrl){
   public static TreatmentResponse from(CropTreatment t){return new TreatmentResponse(t.getId(),t.getDiseaseOrPest(),t.getObservedDate(),t.getTreatmentName(),t.getQuantity(),t.getCost(),t.getApplicationDate(),t.getObservation(),t.getPhotoUrl());}}
 public record VehicleRequest(@NotBlank String vehicleType,String registrationNumber,@PositiveOrZero BigDecimal loadCapacityQuintals,String serviceAreas,@PositiveOrZero BigDecimal indicativeRatePerKm){}
 public record VehicleResponse(Long id,Long providerId,String providerName,boolean contactSharing,String vehicleType,String registrationNumber,BigDecimal loadCapacityQuintals,String serviceAreas,BigDecimal indicativeRatePerKm){
   public static VehicleResponse from(Vehicle v){return new VehicleResponse(v.getId(),v.getProvider().getId(),v.getProvider().getName(),v.getProvider().getContactVisibility()!=ContactVisibility.HIDDEN,v.getVehicleType(),v.getRegistrationNumber(),v.getLoadCapacityQuintals(),v.getServiceAreas(),v.getIndicativeRatePerKm());}}
 public record TransportEstimateRequest(@NotBlank String pickupLocation,@NotBlank String deliveryLocation,
   @Positive BigDecimal quantityQuintals,@NotBlank String vehicleType,@PositiveOrZero BigDecimal distanceKm){}
 public record TransportEstimateResponse(BigDecimal estimatedCost,String currency,boolean estimateOnly,String note){}
 public record TransportBookingRequest(Long dealId,@NotNull Long providerId,Long vehicleId,@NotBlank String pickupLocation,
   @NotBlank String deliveryLocation,LocalDate bookingDate,@PositiveOrZero BigDecimal agreedCost){}
 public record TransportBookingResponse(Long id,Long dealId,Long bookedById,String bookedByName,Long providerId,String providerName,Long vehicleId,String pickupLocation,String deliveryLocation,LocalDate bookingDate,BigDecimal agreedCost,BookingStatus status){
   public static TransportBookingResponse from(TransportBooking b){return new TransportBookingResponse(b.getId(),b.getDeal()==null?null:b.getDeal().getId(),b.getBookedBy().getId(),b.getBookedBy().getName(),b.getProvider().getId(),b.getProvider().getName(),b.getVehicle()==null?null:b.getVehicle().getId(),b.getPickupLocation(),b.getDeliveryLocation(),b.getBookingDate(),b.getAgreedCost(),b.getStatus());}}
 public record VoiceParseRequest(@NotBlank String transcript){}
 public record VoiceParseResponse(String transcript,String cropName,ExpenseCategory category,BigDecimal amount,LocalDate date,boolean requiresConfirmation,String note){}
 public record CropRequest(@NotBlank String name,String category){}
 public record CropResponse(Long id,String name,String category){
   public static CropResponse from(Crop c){return new CropResponse(c.getId(),c.getName(),c.getCategory());}}
 public record ReportRequest(@NotBlank String targetType,Long targetId,@NotBlank String reason){}
 public record ReportResponse(Long id,String reporterName,String targetType,Long targetId,String reason,ReportStatus status){
   public static ReportResponse from(Report r){return new ReportResponse(r.getId(),r.getReporter().getName(),r.getTargetType(),r.getTargetId(),r.getReason(),r.getStatus());}}
 public record AdminAuditLogResponse(Long id,Long actorId,String actorName,String action,String targetType,Long targetId,String reason,LocalDateTime createdAt){
   public static AdminAuditLogResponse from(AdminAuditLog a){return new AdminAuditLogResponse(a.getId(),a.getActor().getId(),a.getActor().getName(),a.getAction(),a.getTargetType(),a.getTargetId(),a.getReason(),a.getCreatedAt());}}
 public record OtpRequest(@NotBlank @Pattern(regexp="^[6-9]\\d{9}$") String mobile){}
 public record OtpVerifyRequest(@NotBlank @Pattern(regexp="^[6-9]\\d{9}$") String mobile,@NotBlank String otp){}
 public record OtpResponse(String message,String devOtpNote){}
 public record HistoryResponse(List<ListingResponse> listings,List<RequirementResponse> requirements,List<DealResponse> deals,List<OfferResponse> offers){}
}
