package com.queue.queue;
import jakarta.persistence.*;
@Entity @Table(name="services")

public class ServiceItem {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String sector, name;
	 public ServiceItem(){}
	 public ServiceItem(String sector,String name){this.sector=sector;this.name=name;}

}
