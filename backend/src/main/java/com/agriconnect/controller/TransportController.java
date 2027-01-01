package com.agriconnect.controller;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.BookingStatus;
import com.agriconnect.service.TransportService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/transport")
public class TransportController {
 private final TransportService transport;
 public TransportController(TransportService t){transport=t;}
 @GetMapping("/vehicles") List<VehicleResponse> directory(@RequestParam(required=false) String vehicleType){
  return transport.directory(vehicleType);}
 @PostMapping("/vehicles") ResponseEntity<VehicleResponse> addVehicle(@Valid @RequestBody VehicleRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(transport.addVehicle(r));}
 @PostMapping("/estimate") TransportEstimateResponse estimate(@Valid @RequestBody TransportEstimateRequest r){
  return transport.estimate(r);}
 @PostMapping("/bookings") ResponseEntity<TransportBookingResponse> book(@Valid @RequestBody TransportBookingRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(transport.book(r));}
 @GetMapping("/bookings/mine") List<TransportBookingResponse> myBookings(){return transport.myBookings();}
 @PatchMapping("/bookings/{id}/status") TransportBookingResponse updateStatus(
   @PathVariable Long id,@RequestParam BookingStatus status){
  return transport.updateBookingStatus(id,status);}
}
