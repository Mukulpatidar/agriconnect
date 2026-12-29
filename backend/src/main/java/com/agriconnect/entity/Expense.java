package com.agriconnect.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="expenses")
public class Expense {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="crop_season_id",nullable=false)
 private CropSeason cropSeason;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private ExpenseCategory category;
 @Column(nullable=false)
 private BigDecimal amount;
 private LocalDate expenseDate;
 private String note;
 public Expense() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public CropSeason getCropSeason(){return cropSeason;} public void setCropSeason(CropSeason cropSeason){this.cropSeason=cropSeason;}
 public ExpenseCategory getCategory(){return category;} public void setCategory(ExpenseCategory category){this.category=category;}
 public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal amount){this.amount=amount;}
 public LocalDate getExpenseDate(){return expenseDate;} public void setExpenseDate(LocalDate expenseDate){this.expenseDate=expenseDate;}
 public String getNote(){return note;} public void setNote(String note){this.note=note;}
}
