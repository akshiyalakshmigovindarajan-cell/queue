package com.queue.queue;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="notifications")
public class Notification {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long tokenId, facilityId; public String target, type, message; public LocalDateTime createdAt=LocalDateTime.now();
 public Notification(){}
 public Notification(Long tokenId,Long facilityId,String target,String type,String message){
  this.tokenId=tokenId;this.facilityId=facilityId;this.target=target;this.type=type;this.message=message;}
}
