package com.queue.queue;
import jakarta.persistence.*;
@Entity @Table(name="districts")
public class District {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String name, code; public int pinFrom, pinTo;
	 public District(){}
	 public District(String name,String code,int pinFrom,int pinTo){this.name=name;this.code=code;this.pinFrom=pinFrom;this.pinTo=pinTo;}
	}





