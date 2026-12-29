package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="transport_bookings")
public class TransportBooking {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="deal_id")
 private Deal deal;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="provider_id",nullable=false)
 private User provider;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="vehicle_id")
 private Vehicle vehicle;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="booked_by_id",nullable=false)
 private User bookedBy;
 @Column(nullable=false)
 private String pickupLocation;
 @Column(nullable=false)
 private String deliveryLocation;
 private LocalDate bookingDate;
 private BigDecimal agreedCost;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private BookingStatus status;
 public TransportBooking() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public Deal getDeal(){return deal;} public void setDeal(Deal deal){this.deal=deal;}
 public User getProvider(){return provider;} public void setProvider(User provider){this.provider=provider;}
 public Vehicle getVehicle(){return vehicle;} public void setVehicle(Vehicle vehicle){this.vehicle=vehicle;}
 public User getBookedBy(){return bookedBy;} public void setBookedBy(User bookedBy){this.bookedBy=bookedBy;}
 public String getPickupLocation(){return pickupLocation;} public void setPickupLocation(String pickupLocation){this.pickupLocation=pickupLocation;}
 public String getDeliveryLocation(){return deliveryLocation;} public void setDeliveryLocation(String deliveryLocation){this.deliveryLocation=deliveryLocation;}
 public LocalDate getBookingDate(){return bookingDate;} public void setBookingDate(LocalDate bookingDate){this.bookingDate=bookingDate;}
 public BigDecimal getAgreedCost(){return agreedCost;} public void setAgreedCost(BigDecimal agreedCost){this.agreedCost=agreedCost;}
 public BookingStatus getStatus(){return status;} public void setStatus(BookingStatus status){this.status=status;}
 @PrePersist void pp(){if(status==null)status=BookingStatus.REQUESTED;}
}
