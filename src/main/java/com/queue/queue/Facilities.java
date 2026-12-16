package com.queue.queue;
import jakarta.persistence.*;
import java.time.LocalTime;
@Entity @Table(name="facilities")
public class Facilities {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String name, sector; public Long districtId;
	 public LocalTime openingTime, closingTime; public Integer minutesPerPerson;
	 public Facilities(){}
	 public Facilities(String name,String sector,Long districtId){
	  this.name=name;this.sector=sector;this.districtId=districtId;
	  boolean h=sector.equals("HOSPITAL");
	  openingTime=h?LocalTime.of(9,30):LocalTime.of(10,0);
	  closingTime=h?LocalTime.of(20,50):LocalTime.of(16,0);
	  minutesPerPerson=h?10:15;
	 }
}