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
}
