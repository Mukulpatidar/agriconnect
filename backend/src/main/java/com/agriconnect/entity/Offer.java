package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name="offers")
public class Offer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="from_user_id",nullable=false)
 private User fromUser;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="to_user_id",nullable=false)
 private User toUser;
 @Column(nullable=false)
 private String cropName;
 @Column(nullable=false)
 private BigDecimal quantityQuintals;
 @Column(nullable=false)
 private BigDecimal pricePerQuintal;
 private String message;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_offer_id")
 private Offer parentOffer;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="listing_id")
 private CropListing listing;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requirement_id")
 private BuyerRequirement requirement;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private OfferStatus status;
 @Column(nullable=false)
 private LocalDateTime createdAt;
 public Offer() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getFromUser(){return fromUser;} public void setFromUser(User fromUser){this.fromUser=fromUser;}
 public User getToUser(){return toUser;} public void setToUser(User toUser){this.toUser=toUser;}
 public String getCropName(){return cropName;} public void setCropName(String cropName){this.cropName=cropName;}
 public BigDecimal getQuantityQuintals(){return quantityQuintals;} public void setQuantityQuintals(BigDecimal quantityQuintals){this.quantityQuintals=quantityQuintals;}
 public BigDecimal getPricePerQuintal(){return pricePerQuintal;} public void setPricePerQuintal(BigDecimal pricePerQuintal){this.pricePerQuintal=pricePerQuintal;}
 public String getMessage(){return message;} public void setMessage(String message){this.message=message;}
 public Offer getParentOffer(){return parentOffer;} public void setParentOffer(Offer parentOffer){this.parentOffer=parentOffer;}
 public CropListing getListing(){return listing;} public void setListing(CropListing listing){this.listing=listing;}
 public BuyerRequirement getRequirement(){return requirement;} public void setRequirement(BuyerRequirement requirement){this.requirement=requirement;}
 public OfferStatus getStatus(){return status;} public void setStatus(OfferStatus status){this.status=status;}
 public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime createdAt){this.createdAt=createdAt;}
 @PrePersist void pp(){if(createdAt==null)createdAt=LocalDateTime.now(); if(status==null)status=OfferStatus.PENDING;}
}
