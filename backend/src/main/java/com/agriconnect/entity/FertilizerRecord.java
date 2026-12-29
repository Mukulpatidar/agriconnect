package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="fertilizer_records")
public class FertilizerRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="crop_season_id",nullable=false)
 private CropSeason cropSeason;
 @Column(nullable=false)
 private String fertilizerName;
 private String quantity;
 private BigDecimal cost;
 private LocalDate applicationDate;
 private String observation;
 public FertilizerRecord() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public CropSeason getCropSeason(){return cropSeason;} public void setCropSeason(CropSeason cropSeason){this.cropSeason=cropSeason;}
 public String getFertilizerName(){return fertilizerName;} public void setFertilizerName(String fertilizerName){this.fertilizerName=fertilizerName;}
 public String getQuantity(){return quantity;} public void setQuantity(String quantity){this.quantity=quantity;}
 public BigDecimal getCost(){return cost;} public void setCost(BigDecimal cost){this.cost=cost;}
 public LocalDate getApplicationDate(){return applicationDate;} public void setApplicationDate(LocalDate applicationDate){this.applicationDate=applicationDate;}
 public String getObservation(){return observation;} public void setObservation(String observation){this.observation=observation;}
}
