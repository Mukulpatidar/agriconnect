package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Entity @Table(name="buyer_requirements")
public class BuyerRequirement {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="buyer_id",nullable=false)
 private User buyer;
 @Column(nullable=false)
 private String cropName;
 @Column(nullable=false)
 private BigDecimal requiredQuantityQuintals;
 private BigDecimal targetPricePerQuintal;
 private String qualityNotes;
 private BigDecimal maxMoisturePercent;
 @Column(nullable=false)
 private String deliveryDistrict;
 private LocalDate requiredBy;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private RequirementStatus status;
 @Column(nullable=false)
 private LocalDateTime createdAt;
 public BuyerRequirement() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getBuyer(){return buyer;} public void setBuyer(User buyer){this.buyer=buyer;}
 public String getCropName(){return cropName;} public void setCropName(String cropName){this.cropName=cropName;}
 public BigDecimal getRequiredQuantityQuintals(){return requiredQuantityQuintals;} public void setRequiredQuantityQuintals(BigDecimal requiredQuantityQuintals){this.requiredQuantityQuintals=requiredQuantityQuintals;}
 public BigDecimal getTargetPricePerQuintal(){return targetPricePerQuintal;} public void setTargetPricePerQuintal(BigDecimal targetPricePerQuintal){this.targetPricePerQuintal=targetPricePerQuintal;}
 public String getQualityNotes(){return qualityNotes;} public void setQualityNotes(String qualityNotes){this.qualityNotes=qualityNotes;}
 public BigDecimal getMaxMoisturePercent(){return maxMoisturePercent;} public void setMaxMoisturePercent(BigDecimal maxMoisturePercent){this.maxMoisturePercent=maxMoisturePercent;}
 public String getDeliveryDistrict(){return deliveryDistrict;} public void setDeliveryDistrict(String deliveryDistrict){this.deliveryDistrict=deliveryDistrict;}
 public LocalDate getRequiredBy(){return requiredBy;} public void setRequiredBy(LocalDate requiredBy){this.requiredBy=requiredBy;}
 public RequirementStatus getStatus(){return status;} public void setStatus(RequirementStatus status){this.status=status;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
 @PrePersist void prePersist(){ if(createdAt==null) createdAt=LocalDateTime.now(); if(status==null) status=RequirementStatus.OPEN; }
}
