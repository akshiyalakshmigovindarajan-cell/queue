package com.queue.queue;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="tokens")

public class Token {
	 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String tokenNo, districtCode, sector, name, phone, pincode, status="WAITING";
	 public Integer age, counter;
	 public Long facilityId, serviceId;
	 public boolean emergency;
	 public LocalDate tokenDate;
	 public LocalDateTime createdAt, calledAt, doneAt;

}
