package com.queue.queue;
import jakarta.persistence.*;
@Entity @Table(name="facilities")
public class Facilities {
	 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String name, sector; public Long districtId;
	 public Facilities(){}
	 public Facilities(String name,String sector,Long districtId){this.name=name;this.sector=sector;this.districtId=districtId;}

}
