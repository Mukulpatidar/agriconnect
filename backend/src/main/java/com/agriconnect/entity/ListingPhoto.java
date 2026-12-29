package com.agriconnect.entity;
import jakarta.persistence.*;
@Entity @Table(name="listing_photos")
public class ListingPhoto {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="listing_id",nullable=false)
 private CropListing listing;
 @Column(nullable=false)
 private String photoUrl;
 public ListingPhoto() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public CropListing getListing(){return listing;} public void setListing(CropListing listing){this.listing=listing;}
 public String getPhotoUrl(){return photoUrl;} public void setPhotoUrl(String photoUrl){this.photoUrl=photoUrl;}
}
