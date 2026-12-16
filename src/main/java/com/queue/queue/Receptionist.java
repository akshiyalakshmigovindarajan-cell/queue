package com.queue.queue;
import jakarta.persistence.*;
@Entity @Table(name="receptionists")
public class Receptionist {
	@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
	 public String name;
	 @Column(unique=true) public String email;
	 public String password, domain, branch, district;   // password is stored BCrypt-encrypted
	 public Long facilityId;                              // links this receptionist to ONE branch
	 public Receptionist(){}
	 public Receptionist(String name,String email,String password,String domain,String branch,String district,Long facilityId){
	  this.name=name;this.email=email;this.password=password;this.domain=domain;this.branch=branch;this.district=district;this.facilityId=facilityId;}
	}

