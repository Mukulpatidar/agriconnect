package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="vehicles")
public class Vehicle {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="provider_id",nullable=false)
 private User provider;
 @Column(nullable=false)
 private String vehicleType;
 private String registrationNumber;
 private BigDecimal loadCapacityQuintals;
 private String serviceAreas;
 private BigDecimal indicativeRatePerKm;
 public Vehicle() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getProvider(){return provider;} public void setProvider(User provider){this.provider=provider;}
 public String getVehicleType(){return vehicleType;} public void setVehicleType(String vehicleType){this.vehicleType=vehicleType;}
 public String getRegistrationNumber(){return registrationNumber;} public void setRegistrationNumber(String registrationNumber){this.registrationNumber=registrationNumber;}
 public BigDecimal getLoadCapacityQuintals(){return loadCapacityQuintals;} public void setLoadCapacityQuintals(BigDecimal loadCapacityQuintals){this.loadCapacityQuintals=loadCapacityQuintals;}
 public String getServiceAreas(){return serviceAreas;} public void setServiceAreas(String serviceAreas){this.serviceAreas=serviceAreas;}
 public BigDecimal getIndicativeRatePerKm(){return indicativeRatePerKm;} public void setIndicativeRatePerKm(BigDecimal indicativeRatePerKm){this.indicativeRatePerKm=indicativeRatePerKm;}
}
