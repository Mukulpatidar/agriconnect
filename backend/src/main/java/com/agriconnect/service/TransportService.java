package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.List;
import java.util.Map;
/** PDF section 6: provider directory, vehicles, estimate-only calculator, optional booking. */
@Service
public class TransportService {
 private final VehicleRepository vehicles; private final TransportBookingRepository bookings;
 private final UserRepository users; private final DealRepository deals;
 private final CurrentUserService current;
 // Indicative demo rates (Rs per km). Real quote always comes from the provider.
 private static final Map<String,BigDecimal> DEMO_RATES=Map.of(
  "tractor trolley",new BigDecimal("35"),"pickup",new BigDecimal("45"),
  "mini truck",new BigDecimal("60"),"truck",new BigDecimal("85"));
 public TransportService(VehicleRepository v,TransportBookingRepository b,UserRepository u,
   DealRepository d,CurrentUserService c){vehicles=v;bookings=b;users=u;deals=d;current=c;}
 @Transactional(readOnly=true) public List<VehicleResponse> directory(String vehicleType){
  List<Vehicle> all=vehicleType==null||vehicleType.isBlank()
   ?vehicles.findAll():vehicles.findByVehicleTypeContainingIgnoreCase(vehicleType);
  return all.stream().map(VehicleResponse::from).toList();}
 @Transactional public VehicleResponse addVehicle(VehicleRequest r){
  User me=current.require();
  if(me.getRole()!=Role.TRANSPORT_PROVIDER&&me.getRole()!=Role.ADMIN)
   throw ApiException.forbidden("Only transport providers add vehicles");
  Vehicle v=new Vehicle(); v.setProvider(me);v.setVehicleType(r.vehicleType());
  v.setRegistrationNumber(r.registrationNumber());v.setLoadCapacityQuintals(r.loadCapacityQuintals());
  v.setServiceAreas(r.serviceAreas());v.setIndicativeRatePerKm(r.indicativeRatePerKm());
  return VehicleResponse.from(vehicles.save(v));}
 public TransportEstimateResponse estimate(TransportEstimateRequest r){
  BigDecimal rate=DEMO_RATES.getOrDefault(r.vehicleType().toLowerCase(),new BigDecimal("60"));
  BigDecimal distance=r.distanceKm()==null?new BigDecimal("50"):r.distanceKm();
  BigDecimal cost=rate.multiply(distance).setScale(0,RoundingMode.HALF_UP);
  return new TransportEstimateResponse(cost,"INR",true,
   "Estimate only ("+r.vehicleType()+", "+distance+" km at indicative Rs "+rate+"/km). "
   +"Final price depends on load, road access, return trip and waiting time - confirm with provider.");}
 @Transactional public TransportBookingResponse book(TransportBookingRequest r){
  User me=current.require();
  TransportBooking b=new TransportBooking(); b.setBookedBy(me);
  b.setProvider(users.findById(r.providerId()).orElseThrow(()->ApiException.notFound("Provider not found")));
  if(r.dealId()!=null) b.setDeal(deals.findById(r.dealId())
    .orElseThrow(()->ApiException.notFound("Deal not found")));
  if(r.vehicleId()!=null) b.setVehicle(vehicles.findById(r.vehicleId())
    .orElseThrow(()->ApiException.notFound("Vehicle not found")));
  b.setPickupLocation(r.pickupLocation());b.setDeliveryLocation(r.deliveryLocation());
  b.setBookingDate(r.bookingDate());b.setAgreedCost(r.agreedCost());
  return TransportBookingResponse.from(bookings.save(b));}
 @Transactional(readOnly=true) public List<TransportBookingResponse> myBookings(){
  User me=current.require();
  return bookings.findByBookedByIdOrProviderId(me.getId(),me.getId())
   .stream().map(TransportBookingResponse::from).toList();}
 @Transactional public TransportBookingResponse updateBookingStatus(Long bookingId,BookingStatus next){
  User me=current.require();
  TransportBooking b=bookings.findById(bookingId)
   .orElseThrow(()->ApiException.notFound("Booking not found. / बुकिंग नहीं मिली।"));
  boolean isProvider=b.getProvider().getId().equals(me.getId());
  boolean isRequester=b.getBookedBy().getId().equals(me.getId());
  if(!isProvider&&!isRequester)
   throw ApiException.forbidden("You can only update your own transport bookings. / आप केवल अपनी परिवहन बुकिंग अपडेट कर सकते हैं।");
  BookingStatus curr=b.getStatus();
  if(next==BookingStatus.CONFIRMED){
   if(!isProvider)
    throw ApiException.forbidden("Only the transport provider can accept a booking. / केवल परिवहन प्रदाता बुकिंग स्वीकार कर सकता है।");
   if(curr!=BookingStatus.REQUESTED)
    throw ApiException.badRequest("Only REQUESTED bookings can be accepted. / केवल लंबित (REQUESTED) बुकिंग स्वीकार की जा सकती है।");
  } else if(next==BookingStatus.CANCELLED){
   if(curr!=BookingStatus.REQUESTED)
    throw ApiException.badRequest("Only REQUESTED bookings can be rejected or cancelled. / केवल लंबित बुकिंग अस्वीकार या रद्द की जा सकती है।");
  } else if(next==BookingStatus.COMPLETED){
   if(!isProvider)
    throw ApiException.forbidden("Only the transport provider can mark a booking completed. / केवल परिवहन प्रदाता बुकिंग पूर्ण चिह्नित कर सकता है।");
   if(curr!=BookingStatus.CONFIRMED)
    throw ApiException.badRequest("Only CONFIRMED bookings can be completed. / केवल स्वीकृत बुकिंग पूर्ण की जा सकती है।");
  } else {
   throw ApiException.badRequest("Invalid booking status transition. / अमान्य बुकिंग स्थिति परिवर्तन।");
  }
  b.setStatus(next);
  return TransportBookingResponse.from(bookings.save(b));}
}
