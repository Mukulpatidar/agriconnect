package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Entity @Table(name="crop_listings")
public class CropListing {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="farmer_id",nullable=false)
 private User farmer;
 @Column(nullable=false)
 private String cropName;
 @Column(nullable=false)
 private BigDecimal quantityQuintals;
 private BigDecimal expectedPricePerQuintal;
 private String qualityNotes;
 private BigDecimal moisturePercent;
 @Column(nullable=false)
 private String district;
 private String village;
 private LocalDate availableFrom;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private ListingStatus status;
 @Column(nullable=false)
 private LocalDateTime createdAt;
 public CropListing() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getFarmer(){return farmer;} public void setFarmer(User farmer){this.farmer=farmer;}
 public String getCropName(){return cropName;} public void setCropName(String cropName){this.cropName=cropName;}
 public BigDecimal getQuantityQuintals(){return quantityQuintals;} public void setQuantityQuintals(BigDecimal quantityQuintals){this.quantityQuintals=quantityQuintals;}
 public BigDecimal getExpectedPricePerQuintal(){return expectedPricePerQuintal;} public void setExpectedPricePerQuintal(BigDecimal expectedPricePerQuintal){this.expectedPricePerQuintal=expectedPricePerQuintal;}
 public String getQualityNotes(){return qualityNotes;} public void setQualityNotes(String qualityNotes){this.qualityNotes=qualityNotes;}
 public BigDecimal getMoisturePercent(){return moisturePercent;} public void setMoisturePercent(BigDecimal moisturePercent){this.moisturePercent=moisturePercent;}
 public String getDistrict(){return district;} public void setDistrict(String district){this.district=district;}
 public String getVillage(){return village;} public void setVillage(String village){this.village=village;}
 public LocalDate getAvailableFrom(){return availableFrom;} public void setAvailableFrom(LocalDate availableFrom){this.availableFrom=availableFrom;}
 public ListingStatus getStatus(){return status;} public void setStatus(ListingStatus status){this.status=status;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
 @PrePersist void prePersist(){ if(createdAt==null) createdAt=LocalDateTime.now(); if(status==null) status=ListingStatus.AVAILABLE; }
}
