package com.agriconnect.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "deals")
public class Deal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    @Column(nullable = false, length = 120)
    private String cropName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantityQuintals;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal agreedPricePerQuintal;

    @Column(length = 500)
    private String qualityNotes;

    @Column(precision = 5, scale = 2)
    private BigDecimal moisturePercent;

    @Column(length = 300)
    private String deliveryLocation;
    private LocalDate expectedDeliveryDate;
    private LocalDate paymentDueDate;

    @Column(length = 500)
    private String paymentTerms;

    @Column(nullable = false)
    private boolean farmerConfirmed;

    @Column(nullable = false)
    private boolean buyerConfirmed;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_offer_id", unique = true)
    private Offer acceptedOffer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DealStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Deal() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }
    public User getBuyer() { return buyer; }
    public void setBuyer(User buyer) { this.buyer = buyer; }
    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }
    public BigDecimal getQuantityQuintals() { return quantityQuintals; }
    public void setQuantityQuintals(BigDecimal quantityQuintals) { this.quantityQuintals = quantityQuintals; }
    public BigDecimal getAgreedPricePerQuintal() { return agreedPricePerQuintal; }
    public void setAgreedPricePerQuintal(BigDecimal agreedPricePerQuintal) { this.agreedPricePerQuintal = agreedPricePerQuintal; }
    public String getQualityNotes() { return qualityNotes; }
    public void setQualityNotes(String qualityNotes) { this.qualityNotes = qualityNotes; }
    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public void setMoisturePercent(BigDecimal moisturePercent) { this.moisturePercent = moisturePercent; }
    public String getDeliveryLocation() { return deliveryLocation; }
    public void setDeliveryLocation(String deliveryLocation) { this.deliveryLocation = deliveryLocation; }
    public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public void setExpectedDeliveryDate(LocalDate expectedDeliveryDate) { this.expectedDeliveryDate = expectedDeliveryDate; }
    public LocalDate getPaymentDueDate() { return paymentDueDate; }
    public void setPaymentDueDate(LocalDate paymentDueDate) { this.paymentDueDate = paymentDueDate; }
    public String getPaymentTerms() { return paymentTerms; }
    public void setPaymentTerms(String paymentTerms) { this.paymentTerms = paymentTerms; }
    public boolean isFarmerConfirmed() { return farmerConfirmed; }
    public void setFarmerConfirmed(boolean farmerConfirmed) { this.farmerConfirmed = farmerConfirmed; }
    public boolean isBuyerConfirmed() { return buyerConfirmed; }
    public void setBuyerConfirmed(boolean buyerConfirmed) { this.buyerConfirmed = buyerConfirmed; }
    public Offer getAcceptedOffer() { return acceptedOffer; }
    public void setAcceptedOffer(Offer acceptedOffer) { this.acceptedOffer = acceptedOffer; }
    public DealStatus getStatus() { return status; }
    public void setStatus(DealStatus status) { this.status = status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @PrePersist
    void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null) status = DealStatus.DRAFT;
        if (paymentStatus == null) paymentStatus = PaymentStatus.PENDING;
    }
}
