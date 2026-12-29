package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="crop_treatments")
public class CropTreatment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="crop_season_id",nullable=false)
 private CropSeason cropSeason;
 @Column(nullable=false)
 private String diseaseOrPest;
 private LocalDate observedDate;
 private String treatmentName;
 private String quantity;
 private BigDecimal cost;
 private LocalDate applicationDate;
 private String observation;
 private String photoUrl;
 public CropTreatment() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public CropSeason getCropSeason(){return cropSeason;} public void setCropSeason(CropSeason cropSeason){this.cropSeason=cropSeason;}
 public String getDiseaseOrPest(){return diseaseOrPest;} public void setDiseaseOrPest(String diseaseOrPest){this.diseaseOrPest=diseaseOrPest;}
 public LocalDate getObservedDate(){return observedDate;} public void setObservedDate(LocalDate observedDate){this.observedDate=observedDate;}
 public String getTreatmentName(){return treatmentName;} public void setTreatmentName(String treatmentName){this.treatmentName=treatmentName;}
 public String getQuantity(){return quantity;} public void setQuantity(String quantity){this.quantity=quantity;}
 public BigDecimal getCost(){return cost;} public void setCost(BigDecimal cost){this.cost=cost;}
 public LocalDate getApplicationDate(){return applicationDate;} public void setApplicationDate(LocalDate applicationDate){this.applicationDate=applicationDate;}
 public String getObservation(){return observation;} public void setObservation(String observation){this.observation=observation;}
 public String getPhotoUrl(){return photoUrl;} public void setPhotoUrl(String photoUrl){this.photoUrl=photoUrl;}
}
