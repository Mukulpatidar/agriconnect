package com.agriconnect.entity;
import jakarta.persistence.*;
@Entity @Table(name="saved_connections")
public class SavedConnection {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id",nullable=false)
 private User owner;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="connection_id",nullable=false)
 private User connection;
 private String note;
 public SavedConnection() {}
 public Long getId(){return id;} public void setId(Long id){this.id=id;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;}
 public User getConnection(){return connection;} public void setConnection(User connection){this.connection=connection;}
 public String getNote(){return note;} public void setNote(String note){this.note=note;}
}
