package com.queue.queue;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="tokens")
public class Token {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String tokenNo, districtCode, sector, name, phone, pincode, branch, status="WAITING";
 public Integer age, counter, tokenNumber;
 public Long facilityId, serviceId;
 public String serviceName;
 public String cancelReason, cancelType, reissuedAs; public Long reissuedId;
 public boolean emergency;
 public LocalDate tokenDate;
 public LocalTime allottedStartTime, allottedEndTime;
 public LocalDateTime createdAt, calledAt, doneAt;
 public String cancelledBy;
 public LocalDateTime cancelledAt;
}