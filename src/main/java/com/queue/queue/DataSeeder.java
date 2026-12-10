package com.queue.queue;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
 final DistrictRepo dr; final FacilityRepo fr; final ServiceRepo sr;
 public DataSeeder(DistrictRepo dr,FacilityRepo fr,ServiceRepo sr){this.dr=dr;this.fr=fr;this.sr=sr;}
 public void run(String... args){
  if(dr.count()>0) return;
  District s=dr.save(new District("Salem","SAL",636001,636700));
  District d=dr.save(new District("Dharmapuri","DRM",636701,636999));
  fr.save(new Facilities("Salem Government Hospital","HOSPITAL",s.id));
  fr.save(new Facilities("Salem City Hospital","HOSPITAL",s.id));
  fr.save(new Facilities("SBI Salem Main Branch","BANKING",s.id));
  fr.save(new Facilities("Dharmapuri Government Hospital","HOSPITAL",d.id));
  fr.save(new Facilities("Indian Bank Dharmapuri","BANKING",d.id));
  for(String n:new String[]{"Normal Checkup","Fever / Cold / Cough","Emergency","Lab Test / Blood Test","Vaccination","Specialist Consultation"}) sr.save(new ServiceItem("HOSPITAL",n));
  for(String n:new String[]{"Deposit","Withdrawal","ATM Card Issue / Lost","New Account Opening","Loan Enquiry","Passbook Update"}) sr.save(new ServiceItem("BANKING",n));
 }
}


