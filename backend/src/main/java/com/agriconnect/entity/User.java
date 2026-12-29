package com.agriconnect.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false)
 private String name;
 @Column(nullable=false,unique=true)
 private String email;
 @Column(nullable=false)
 private String passwordHash;
 @Column(nullable=false)
 private String mobile;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private Role role;
 private String village;
 @Column(nullable=false)
 private String district;
 @Column(length=120)
 private String state;
 private String preferredLanguage;
 private boolean phoneVerified;
 @Column(nullable=false)
 private String businessName;
 private String businessLocation;
 private String cropsPurchased;
 private String serviceAreas;
 @Column(length=500)
 private String vehicleTypes;
 @Enumerated(EnumType.STRING) private VerificationStatus verificationStatus;
 @Enumerated(EnumType.STRING) private ContactVisibility contactVisibility;
 private LocalDateTime createdAt;
 public User() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public String getName(){return name;} public void setName(String name){this.name=name;}
 public String getEmail(){return email;} public void setEmail(String email){this.email=email;}
 public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String passwordHash){this.passwordHash=passwordHash;}
 public String getMobile(){return mobile;} public void setMobile(String mobile){this.mobile=mobile;}
 public Role getRole(){return role;} public void setRole(Role role){this.role=role;}
 public String getVillage(){return village;} public void setVillage(String village){this.village=village;}
 public String getDistrict(){return district;} public void setDistrict(String district){this.district=district;}
 public String getState(){return state;} public void setState(String state){this.state=state;}
 public String getPreferredLanguage(){return preferredLanguage;} public void setPreferredLanguage(String preferredLanguage){this.preferredLanguage=preferredLanguage;}
 public boolean getPhoneVerified(){return phoneVerified;} public void setPhoneVerified(boolean phoneVerified){this.phoneVerified=phoneVerified;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}

 public String getBusinessName(){return businessName;} public void setBusinessName(String v){businessName=v;}
 public String getBusinessLocation(){return businessLocation;} public void setBusinessLocation(String v){businessLocation=v;}
 public String getCropsPurchased(){return cropsPurchased;} public void setCropsPurchased(String v){cropsPurchased=v;}
 public String getServiceAreas(){return serviceAreas;} public void setServiceAreas(String v){serviceAreas=v;}
 public String getVehicleTypes(){return vehicleTypes;} public void setVehicleTypes(String v){vehicleTypes=v;}
 public VerificationStatus getVerificationStatus(){return verificationStatus;} public void setVerificationStatus(VerificationStatus v){verificationStatus=v;}
 public ContactVisibility getContactVisibility(){return contactVisibility;} public void setContactVisibility(ContactVisibility v){contactVisibility=v;}
 @PrePersist void prePersist(){ if(createdAt==null) createdAt=LocalDateTime.now(); if(verificationStatus==null) verificationStatus=VerificationStatus.UNVERIFIED; if(contactVisibility==null) contactVisibility=ContactVisibility.ON_CONTACT; if(businessName==null) businessName=name; }
}
