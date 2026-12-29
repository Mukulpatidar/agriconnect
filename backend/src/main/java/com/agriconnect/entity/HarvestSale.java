package com.agriconnect.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "harvest_sales")
public class HarvestSale {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crop_season_id", nullable = false)
    private CropSeason cropSeason;

    @Column(name = "quantity_sold_quintals", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantitySoldQuintals;

    @Column(name = "price_per_quintal", nullable = false, precision = 12, scale = 2)
    private BigDecimal pricePerQuintal;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "buyer_note", length = 500)
    private String buyerNote;

    public Long getId() { return id; }
    public CropSeason getCropSeason() { return cropSeason; }
    public void setCropSeason(CropSeason cropSeason) { this.cropSeason = cropSeason; }
    public BigDecimal getQuantitySoldQuintals() { return quantitySoldQuintals; }
    public void setQuantitySoldQuintals(BigDecimal quantitySoldQuintals) { this.quantitySoldQuintals = quantitySoldQuintals; }
    public BigDecimal getPricePerQuintal() { return pricePerQuintal; }
    public void setPricePerQuintal(BigDecimal pricePerQuintal) { this.pricePerQuintal = pricePerQuintal; }
    public LocalDate getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDate saleDate) { this.saleDate = saleDate; }
    public String getBuyerNote() { return buyerNote; }
    public void setBuyerNote(String buyerNote) { this.buyerNote = buyerNote; }
}
