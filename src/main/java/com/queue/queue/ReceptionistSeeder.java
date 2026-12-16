package com.queue.queue;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class ReceptionistSeeder implements CommandLineRunner {
	final ReceptionistRepo rr; final FacilityRepo fr; final PasswordEncoder pe;
	 public ReceptionistSeeder(ReceptionistRepo rr,FacilityRepo fr,PasswordEncoder pe){this.rr=rr;this.fr=fr;this.pe=pe;}
	 public void run(String... args){
	  seed("Salem Govt Hospital Reception","hospital.salem@gmail.com","Hosp@123","HOSPITAL","Salem Government Hospital","Salem");
	  seed("Salem City Hospital Reception","hospital.salemcity@gmail.com","Hosp@123","HOSPITAL","Salem City Hospital","Salem");
	  seed("Dharmapuri Hospital Reception","hospital.dharmapuri@gmail.com","Hosp@123","HOSPITAL","Dharmapuri Government Hospital","Dharmapuri");
	  seed("SBI Salem Reception","bank.salem@gmail.com","Bank@123","BANKING","SBI Salem Main Branch","Salem");
	  seed("Indian Bank Dharmapuri Reception","bank.dharmapuri@gmail.com","Bank@123","BANKING","Indian Bank Dharmapuri","Dharmapuri");
	 }
	 void seed(String name,String email,String pw,String domain,String branch,String district){
	  if(rr.findByEmail(email).isPresent()) return;
	  fr.findAll().stream().filter(f->f.name.equals(branch)).findFirst()
	   .ifPresent(f->rr.save(new Receptionist(name,email,pe.encode(pw),domain,branch,district,f.id)));
	 }
	}
