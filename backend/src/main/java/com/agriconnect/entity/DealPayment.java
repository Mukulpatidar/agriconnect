package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="deal_payments")
public class DealPayment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="deal_id",nullable=false)
 private Deal deal;
 @Column(nullable=false,precision=12,scale=2)
 private BigDecimal amount;
 private LocalDate paymentDate;
 @Column(length=100)
 private String method;
 @Column(length=500)
 private String note;
 public DealPayment() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public Deal getDeal(){return deal;} public void setDeal(Deal deal){this.deal=deal;}
 public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal amount){this.amount=amount;}
 public LocalDate getPaymentDate(){return paymentDate;} public void setPaymentDate(LocalDate paymentDate){this.paymentDate=paymentDate;}
 public String getMethod(){return method;} public void setMethod(String method){this.method=method;}
 public String getNote(){return note;} public void setNote(String note){this.note=note;}
}
