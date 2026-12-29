package com.agriconnect.entity;
import jakarta.persistence.*;
@Entity @Table(name="requirement_photos")
public class RequirementPhoto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requirement_id",nullable=false)
 private BuyerRequirement requirement;
 @Column(nullable=false)
 private String photoUrl;
 public RequirementPhoto() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public BuyerRequirement getRequirement(){return requirement;} public void setRequirement(BuyerRequirement requirement){this.requirement=requirement;}
 public String getPhotoUrl(){return photoUrl;} public void setPhotoUrl(String photoUrl){this.photoUrl=photoUrl;}
}
