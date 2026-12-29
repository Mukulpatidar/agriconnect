package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="mandi_prices")
public class MandiPrice {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false)
 private String cropName;
 @Column(nullable=false)
 private String mandiName;
 @Column(nullable=false)
 private String district;
 @Column(nullable=false)
 private String state;
 @Column(nullable=false)
 private LocalDate priceDate;
 private BigDecimal minPricePerQuintal;
 private BigDecimal maxPricePerQuintal;
 private BigDecimal modalPricePerQuintal;
 @Column(nullable=false)
 private String source;
 public MandiPrice() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public String getCropName(){return cropName;} public void setCropName(String cropName){this.cropName=cropName;}
 public String getMandiName(){return mandiName;} public void setMandiName(String mandiName){this.mandiName=mandiName;}
 public String getDistrict(){return district;} public void setDistrict(String district){this.district=district;}
 public String getState(){return state;} public void setState(String state){this.state=state;}
 public LocalDate getPriceDate(){return priceDate;} public void setPriceDate(LocalDate priceDate){this.priceDate=priceDate;}
 public BigDecimal getMinPricePerQuintal(){return minPricePerQuintal;} public void setMinPricePerQuintal(BigDecimal minPricePerQuintal){this.minPricePerQuintal=minPricePerQuintal;}
 public BigDecimal getMaxPricePerQuintal(){return maxPricePerQuintal;} public void setMaxPricePerQuintal(BigDecimal maxPricePerQuintal){this.maxPricePerQuintal=maxPricePerQuintal;}
 public BigDecimal getModalPricePerQuintal(){return modalPricePerQuintal;} public void setModalPricePerQuintal(BigDecimal modalPricePerQuintal){this.modalPricePerQuintal=modalPricePerQuintal;}
 public String getSource(){return source;} public void setSource(String source){this.source=source;}
}
