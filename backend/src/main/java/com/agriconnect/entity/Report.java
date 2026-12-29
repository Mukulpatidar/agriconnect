package com.agriconnect.entity;
import jakarta.persistence.*;
@Entity @Table(name="reports")
public class Report {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reporter_id",nullable=false)
 private User reporter;
 @Column(nullable=false)
 private String targetType;
 private Long targetId;
 @Column(nullable=false)
 private String reason;
 @Enumerated(EnumType.STRING) @Column(nullable=false)
 private ReportStatus status;
 public Report() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getReporter(){return reporter;} public void setReporter(User reporter){this.reporter=reporter;}
 public String getTargetType(){return targetType;} public void setTargetType(String targetType){this.targetType=targetType;}
 public Long getTargetId(){return targetId;} public void setTargetId(Long targetId){this.targetId=targetId;}
 public String getReason(){return reason;} public void setReason(String reason){this.reason=reason;}
 public ReportStatus getStatus(){return status;} public void setStatus(ReportStatus status){this.status=status;}
 @PrePersist void pp(){if(status==null)status=ReportStatus.OPEN;}
}
