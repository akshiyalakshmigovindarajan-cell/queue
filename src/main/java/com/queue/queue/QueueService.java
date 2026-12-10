package com.queue.queue;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service

public class QueueService {
	 final DistrictRepo dr; final FacilityRepo fr; final TokenRepo tr; final NotificationRepo nr;
	 public QueueService(DistrictRepo dr,FacilityRepo fr,TokenRepo tr,NotificationRepo nr){this.dr=dr;this.fr=fr;this.tr=tr;this.nr=nr;}

	 // Pincode -> district (null means not supported)
	 public District district(String pin){
	  int p; try{ p=Integer.parseInt(pin.trim()); }catch(Exception e){ return null; }
	  return dr.findAll().stream().filter(d->p>=d.pinFrom&&p<=d.pinTo).findFirst().orElse(null);
	 }

	 // Token format: SAL-HOS-001 or SAL-HOS-EMG-001 (resets every day)
	 public synchronized Token book(Token t){
	  Facilities f=fr.findById(t.facilityId).orElseThrow(()->new RuntimeException("Invalid facility"));
	  if(t.pincode!=null&&!t.pincode.isBlank()&&district(t.pincode)==null) throw new RuntimeException("Service not available in your district yet");
	  if(t.name==null||t.name.isBlank()) throw new RuntimeException("Name is required");
	  District d=dr.findById(f.districtId).orElseThrow();
	  t.sector=f.sector; t.districtCode=d.code; t.tokenDate=LocalDate.now(); t.createdAt=LocalDateTime.now(); t.status="WAITING";
	  if(!f.sector.equals("HOSPITAL")) t.emergency=false;
	  long n=tr.countByDistrictCodeAndSectorAndEmergencyAndTokenDate(d.code,t.sector,t.emergency,t.tokenDate)+1;
	  t.tokenNo=d.code+"-"+(t.sector.equals("HOSPITAL")?"HOS":"BNK")+(t.emergency?"-EMG-":"-")+String.format("%03d",n);
	  return tr.save(t);
	 }

	 List<Token> today(Long fid){ return tr.findByFacilityIdAndTokenDate(fid,LocalDate.now()); }

	 // Emergency first, then First Come First Serve
	 public List<Token> waiting(Long fid){
	  return today(fid).stream().filter(t->"WAITING".equals(t.status))
	   .sorted(Comparator.comparing((Token t)->!t.emergency).thenComparing(t->t.createdAt)).toList();
	 }

	 // Average service time in minutes (5 until real data exists)
	 public double avg(Long fid){
	  return today(fid).stream().filter(t->t.calledAt!=null&&t.doneAt!=null)
	   .mapToLong(t->Duration.between(t.calledAt,t.doneAt).toSeconds()).average()
	   .stream().map(s->Math.max(1,s/60.0)).findFirst().orElse(5.0);
	 }

	 // 10-minute alert for both sides (saved once per token)
	 void alerts(Long fid){
	  double a=avg(fid); int i=0;
	  for(Token t:waiting(fid)){
	   long est=Math.round(i*a);
	   if(est<=10&&!nr.existsByTokenId(t.id)){
	    nr.save(new Notification(t.id,fid,"PATIENT","Your turn in "+est+" mins, please come to the counter"));
	    nr.save(new Notification(t.id,fid,"STAFF","Next patient is "+t.name+", Token "+t.tokenNo));
	   }
	   i++;
	  }
	 }

	 public Map<String,Object> status(Long id){
	  Token t=tr.findById(id).orElseThrow(()->new RuntimeException("Token not found"));
	  alerts(t.facilityId);
	  int ahead=0;
	  if("WAITING".equals(t.status)) for(Token x:waiting(t.facilityId)){ if(x.id.equals(t.id)) break; ahead++; }
	  long est=Math.round(ahead*avg(t.facilityId));
	  String alert=null;
	  if("CALLED".equals(t.status)) alert="It's your turn! Please come to Counter "+t.counter;
	  else if("WAITING".equals(t.status)&&est<=10) alert="Your turn in "+est+" mins, please come to the counter";
	  Map<String,Object> m=new HashMap<>();
	  m.put("tokenNo",t.tokenNo); m.put("status",t.status); m.put("peopleAhead",ahead); m.put("estimatedMinutes",est); m.put("alert",alert);
	  m.put("facility",fr.findById(t.facilityId).map(f->f.name).orElse(""));
	  m.put("serving",today(t.facilityId).stream().filter(x->x.calledAt!=null).max(Comparator.comparing(x->x.calledAt)).map(x->x.tokenNo).orElse("-"));
	  return m;
	 }

	 public Map<String,Object> staffView(Long fid){
	  alerts(fid);
	  Map<String,Object> m=new HashMap<>();
	  m.put("waiting",waiting(fid));
	  m.put("serving",today(fid).stream().filter(x->"CALLED".equals(x.status)).toList());
	  m.put("avgMinutes",avg(fid));
	  m.put("notifications",nr.findTop10ByFacilityIdOrderByIdDesc(fid));
	  return m;
	 }

	 // Call Next: finish the token at this counter, then call the next one
	 public Token callNext(Long fid,int counter){
	  LocalDateTime now=LocalDateTime.now();
	  today(fid).stream().filter(x->"CALLED".equals(x.status)&&x.counter!=null&&x.counter==counter)
	   .forEach(x->{x.status="DONE";x.doneAt=now;tr.save(x);});
	  List<Token> w=waiting(fid);
	  if(w.isEmpty()) return null;
	  Token n=w.get(0); n.status="CALLED"; n.counter=counter; n.calledAt=now;
	  return tr.save(n);
	 }
	}

	