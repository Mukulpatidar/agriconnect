package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="crop_seasons")
public class CropSeason {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="farmer_id",nullable=false)
 private User farmer;
 @Column(nullable=false)
 private String cropName;
 @Column(nullable=false)
 private String seasonLabel;
 private Integer seasonYear;
 private LocalDate sowingDate;
 private BigDecimal landSize;
 @Enumerated(EnumType.STRING) @Column(length=20)
 private LandUnit landUnit;
 private BigDecimal estimatedRevenue;
 private BigDecimal actualRevenue;
 public CropSeason() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getFarmer(){return farmer;} public void setFarmer(User farmer){this.farmer=farmer;}
 public String getCropName(){return cropName;} public void setCropName(String cropName){this.cropName=cropName;}
 public String getSeasonLabel(){return seasonLabel;} public void setSeasonLabel(String seasonLabel){this.seasonLabel=seasonLabel;}
 public Integer getSeasonYear(){return seasonYear;} public void setSeasonYear(Integer seasonYear){this.seasonYear=seasonYear;}
 public LocalDate getSowingDate(){return sowingDate;} public void setSowingDate(LocalDate sowingDate){this.sowingDate=sowingDate;}
 public BigDecimal getLandSize(){return landSize;} public void setLandSize(BigDecimal landSize){this.landSize=landSize;}
 public LandUnit getLandUnit(){return landUnit;} public void setLandUnit(LandUnit landUnit){this.landUnit=landUnit;}
 public BigDecimal getEstimatedRevenue(){return estimatedRevenue;} public void setEstimatedRevenue(BigDecimal estimatedRevenue){this.estimatedRevenue=estimatedRevenue;}
 public BigDecimal getActualRevenue(){return actualRevenue;} public void setActualRevenue(BigDecimal actualRevenue){this.actualRevenue=actualRevenue;}
}
