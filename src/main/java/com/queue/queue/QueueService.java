package com.queue.queue;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class QueueService {
 static final int GRACE_MINUTES=15;      // token is cancelled if still waiting this long after its slot ends
 static final int REMINDER_MINUTES=15;   // reminder is sent this long before the slot starts

 final DistrictRepo dr; final FacilityRepo fr; final TokenRepo tr; final NotificationRepo nr; final ServiceRepo sr;
 public QueueService(DistrictRepo dr,FacilityRepo fr,TokenRepo tr,NotificationRepo nr,ServiceRepo sr){this.dr=dr;this.fr=fr;this.tr=tr;this.nr=nr;this.sr=sr;}

 public District district(String pin){
  int p; try{ p=Integer.parseInt(pin.trim()); }catch(Exception e){ return null; }
  return dr.findAll().stream().filter(d->p>=d.pinFrom&&p<=d.pinTo).findFirst().orElse(null);
 }

 List<Token> onDate(Long fid,LocalDate d){ return tr.findByFacilityIdAndTokenDate(fid,d); }
 List<Token> today(Long fid){ return onDate(fid,LocalDate.now()); }
 static int mins(LocalTime t){ return t.getHour()*60+t.getMinute(); }
 static String tm(LocalTime t){ return t.format(DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH)); }

 static String code(String n){ return switch(n){
  case "Normal Checkup"->"NOR"; case "Fever / Cold / Cough"->"FEV"; case "Emergency"->"EMG";
  case "Lab Test / Blood Test"->"LAB"; case "Vaccination"->"VAC"; case "Specialist Consultation"->"SPL";
  case "Deposit"->"DEP"; case "Withdrawal"->"WDR"; case "ATM Card Issue / Lost"->"ATM";
  case "New Account Opening"->"ACC"; case "Loan Enquiry"->"LON"; case "Passbook Update"->"PBK";
  default->{ String c=n.replaceAll("[^A-Za-z]","").toUpperCase(); yield c.length()>3?c.substring(0,3):c; } }; }

 // save a notification (each type is sent only once per token and target)
 void push(Token t,String target,String type,String msg){
  if(nr.existsByTokenIdAndTypeAndTarget(t.id,type,target)) return;
  nr.save(new Notification(t.id,t.facilityId,target,type,msg));
 }

 public synchronized Token book(Token t){
  Facilities f=fr.findById(t.facilityId).orElseThrow(()->new RuntimeException("Invalid facility"));
  ServiceItem sv=sr.findById(t.serviceId).orElseThrow(()->new RuntimeException("Invalid service"));
  if(!sv.sector.equals(f.sector)) throw new RuntimeException("This service is not available at the selected branch");
  if(t.pincode!=null&&!t.pincode.isBlank()&&district(t.pincode)==null) throw new RuntimeException("Service not available in your district yet");
  if(t.name==null||t.name.isBlank()) throw new RuntimeException("Name is required");
  t.name=t.name.trim();
  t.phone=t.phone==null?"":t.phone.trim();
  if(!t.phone.matches("\\d{10}")) throw new RuntimeException("Enter a valid 10-digit phone number");

  final boolean hosp=f.sector.equals("HOSPITAL");
  final String nm=t.name;
  List<Token> mine=tr.findByPhoneAndTokenDateGreaterThanEqual(t.phone,LocalDate.now()).stream()
   .filter(x->"WAITING".equals(x.status)||"CALLED".equals(x.status))
   .filter(x->f.sector.equals(x.sector))
   .filter(x->!hosp||nm.equalsIgnoreCase(x.name==null?"":x.name.trim())).toList();
  mine.stream().filter(x->sv.id.equals(x.serviceId)).findFirst().ifPresent(x->{ throw new RuntimeException(
   (hosp?"This patient":"This phone number")+" already has an active "+sv.name+" token ("+x.tokenNo+", "+x.branch+"). Please complete it before booking another."); });

  District d=dr.findById(f.districtId).orElseThrow();
  LocalTime open=f.openingTime!=null?f.openingTime:LocalTime.of(9,30);
  LocalTime close=f.closingTime!=null?f.closingTime:LocalTime.of(17,0);
  int per=f.minutesPerPerson!=null?f.minutesPerPerson:10;
  LocalDateTime now=LocalDateTime.now();
  LocalDate today=LocalDate.now();

  LocalDate want=t.tokenDate==null?today:t.tokenDate;
  if(want.isBefore(today)||want.isAfter(today.plusDays(6))) throw new RuntimeException("Please choose a date within the next 7 days");

  t.sector=f.sector; t.districtCode=d.code; t.branch=f.name; t.serviceName=sv.name; t.createdAt=now; t.status="WAITING";
  t.emergency=hosp&&sv.name.equals("Emergency");
  if(t.emergency) want=today;

  LocalDate day=want;
  if(!t.emergency){
   int openM=mins(open), closeM=mins(close);
   int nowM=now.getHour()*60+now.getMinute()+(now.getSecond()>0?1:0);
   nowM=((nowM+4)/5)*5;
   int first=(int)(want.toEpochDay()-today.toEpochDay());
   int startM=-1;
   for(int i=first;i<first+7&&startM<0;i++){
    LocalDate dd=today.plusDays(i);
    int s=openM;
    if(i==0) s=Math.max(s,nowM);
    for(Token x:onDate(f.id,dd))      // cancelled slots stay taken, so nobody else's time changes
     if(!x.emergency&&sv.id.equals(x.serviceId)&&x.allottedEndTime!=null) s=Math.max(s,mins(x.allottedEndTime));
    boolean moved=true;
    while(moved){ moved=false;
     for(Token x:mine){
      if(x.emergency||!dd.equals(x.tokenDate)||x.allottedStartTime==null||x.allottedEndTime==null) continue;
      if(s<mins(x.allottedEndTime)&&s+per>mins(x.allottedStartTime)){ s=mins(x.allottedEndTime); moved=true; }
     }
    }
    if(s+per<=closeM){ startM=s; day=dd; }
   }
   if(startM<0) throw new RuntimeException("No slots available right now. Please try later.");
   t.allottedStartTime=LocalTime.of(startM/60,startM%60);
   t.allottedEndTime=t.allottedStartTime.plusMinutes(per);
  }
  t.tokenDate=day;
  long n=onDate(f.id,day).stream().filter(x->sv.id.equals(x.serviceId)).count()+1;
  t.tokenNumber=(int)n;
  t.tokenNo=d.code+"-"+(hosp?"HOS":"BNK")+"-"+code(sv.name)+"-"+String.format("%03d",n);
  Token saved=tr.save(t);
  push(saved,"PATIENT","BOOKED","Token "+saved.tokenNo+" booked successfully at "+saved.branch+" for "+sv.name+
   (saved.emergency?". Emergency: please come immediately.":" on "+day.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.ENGLISH))+", "+tm(saved.allottedStartTime)+" - "+tm(saved.allottedEndTime)+"."));
  return saved;
 }

 // Runs every minute: 15-minute reminders and automatic cancellation of late tokens
 @Scheduled(fixedRate=60000)
 public synchronized void tick(){
  LocalDateTime now=LocalDateTime.now();
  LocalDate today=now.toLocalDate();
  for(Token t:tr.findByTokenDate(today)){
   if(!"WAITING".equals(t.status)||t.emergency||t.allottedStartTime==null||t.allottedEndTime==null) continue;
   LocalDateTime start=LocalDateTime.of(today,t.allottedStartTime), end=LocalDateTime.of(today,t.allottedEndTime);
   if(now.isAfter(end.plusMinutes(GRACE_MINUTES))){
    t.status="EXPIRED"; tr.save(t);
    push(t,"PATIENT","EXPIRED","Your token "+t.tokenNo+" has been cancelled because you did not arrive on time. Please book again.");
    push(t,"STAFF","EXPIRED","Token "+t.tokenNo+" ("+t.name+") was auto-cancelled: late / no-show.");
   } else if(!now.isBefore(start.minusMinutes(REMINDER_MINUTES))){
    long m=Math.max(0,Duration.between(now,start).toMinutes());
    push(t,"PATIENT","REMINDER","Reminder: your "+t.serviceName+" slot at "+t.branch+" starts at "+tm(t.allottedStartTime)+" (in about "+m+" mins). Please reach on time.");
   }
  }
 }

 // Patient cancels: only a WAITING token, confirmed with the phone number. Other tokens are not changed.
 public synchronized Token cancel(Long id,String phone){
  Token t=tr.findById(id).orElseThrow(()->new RuntimeException("Token not found"));
  if(phone==null||!phone.trim().equals(t.phone)) throw new RuntimeException("Phone number does not match this token");
  if(!"WAITING".equals(t.status)) throw new RuntimeException("Only a waiting token can be cancelled");
  t.status="CANCELLED"; tr.save(t);
  push(t,"PATIENT","CANCELLED","Your token "+t.tokenNo+" has been cancelled.");
  push(t,"STAFF","CANCELLED","Token "+t.tokenNo+" ("+t.name+") was cancelled by the patient.");
  return t;
 }

 public List<Token> waiting(Long fid){
  return today(fid).stream().filter(t->"WAITING".equals(t.status))
   .sorted(Comparator.comparing((Token t)->!t.emergency).thenComparing(t->t.createdAt)).toList();
 }
 // Receptionist cancels: LATE / NO_SHOW + TODAY / TOMORROW / PERMANENT
 public synchronized Token cancelByReceptionist(Long fid, Long id, String reason, String cancelType){
  Token t = owned(fid, id);
  boolean wasCalled = "CALLED".equals(t.status);
  if(!wasCalled && !"WAITING".equals(t.status)) throw new RuntimeException("Only a waiting / called token can be cancelled");

  t.status = "CANCELLED";
  t.cancelReason = reason; // LATE / NO_SHOW
  t.cancelType = cancelType; // TODAY / TOMORROW / PERMANENT
  t.cancelledBy = "RECEPTIONIST";
  t.cancelledAt = LocalDateTime.now();
  tr.save(t);

  String reasonText = "NO_SHOW".equals(reason) ? "you did not arrive / failed to come" : "you arrived late";
  String msg;
  if("TODAY".equals(cancelType)){
   msg = "Your token "+t.tokenNo+" was cancelled by receptionist because "+reasonText+". Please check today again - take a new token / contact reception.";
  } else if("TOMORROW".equals(cancelType)){
   msg = "Your token "+t.tokenNo+" was cancelled by receptionist because "+reasonText+". Your visit is moved to tomorrow. Please book / take a token for tomorrow.";
  } else {
   msg = "Your token "+t.tokenNo+" was permanently cancelled by receptionist because "+reasonText+". Please book a new token if needed.";
  }

  push(t, "PATIENT", "CANCELLED", msg);
  push(t, "STAFF", "CANCELLED", "Token "+t.tokenNo+" ("+t.name+") was cancelled by receptionist: "+reason+" - "+cancelType);

  if(wasCalled) activateNext(fid, t.serviceId);
  return t;
 }
 public double avg(Long fid){
  return today(fid).stream().filter(t->t.calledAt!=null&&t.doneAt!=null)
   .mapToLong(t->Duration.between(t.calledAt,t.doneAt).toSeconds()).average()
   .stream().map(s->Math.max(1,s/60.0)).findFirst().orElse(5.0);
 }

 public Map<String,Object> status(Long id){
  Token t=tr.findById(id).orElseThrow(()->new RuntimeException("Token not found"));
  boolean future=t.tokenDate.isAfter(LocalDate.now());
  int ahead=0;
  if(future) ahead=(int)onDate(t.facilityId,t.tokenDate).stream()
   .filter(x->"WAITING".equals(x.status)&&!x.emergency&&x.id<t.id&&t.serviceId.equals(x.serviceId)).count();
  else if("WAITING".equals(t.status)) for(Token x:waiting(t.facilityId)){
   if(!t.serviceId.equals(x.serviceId)) continue;
   if(x.id.equals(t.id)) break;
   ahead++;
  }
  long est=future?0:Math.round(ahead*avg(t.facilityId));
  String alert=null;
  if("CANCELLED".equals(t.status)) alert="This token has been cancelled.";
  else if("EXPIRED".equals(t.status)) alert="This token was cancelled because you did not arrive on time. Please book again.";
  else if(future) alert="Your appointment is on "+t.tokenDate+". Please come at your allotted time.";
  else if("CALLED".equals(t.status)) alert="It's your turn! Please come to Counter "+t.counter;
  else if("WAITING".equals(t.status)&&ahead==0) alert="You are next! Please be ready near the counter.";
  Map<String,Object> m=new HashMap<>();
  m.put("tokenNo",t.tokenNo); m.put("start",t.allottedStartTime); m.put("end",t.allottedEndTime); m.put("calledAt",t.calledAt);
  m.put("status",t.status); m.put("peopleAhead",ahead); m.put("estimatedMinutes",est); m.put("alert",alert);
  m.put("date",t.tokenDate); m.put("future",future);
  m.put("notifications",nr.findTop10ByTokenIdAndTargetOrderByIdDesc(t.id,"PATIENT"));
  m.put("facility",fr.findById(t.facilityId).map(f->f.name).orElse("")+(t.serviceName==null?"":" - "+t.serviceName));
  m.put("serving",onDate(t.facilityId,t.tokenDate).stream().filter(x->x.calledAt!=null&&t.serviceId.equals(x.serviceId))
   .max(Comparator.comparing(x->x.calledAt)).map(x->x.tokenNo).orElse("-"));
  return m;
 }

 // ---------- Receptionist side (limited to the receptionist's own branch) ----------
 public Map<String,Object> staffView(Long fid){
  Map<String,Object> m=new HashMap<>();
  m.put("tokens",today(fid).stream().sorted(Comparator.comparing(t->t.createdAt)).toList());
  m.put("waiting",waiting(fid).size());
  m.put("avgMinutes",avg(fid));
  m.put("notifications",nr.findTop10ByFacilityIdAndTargetOrderByIdDesc(fid,"STAFF"));
  m.put("branch",fr.findById(fid).map(f->f.name).orElse(""));
  m.put("upcoming",tr.findByFacilityIdAndTokenDateAfter(fid,LocalDate.now()).stream().filter(x->"WAITING".equals(x.status))
   .sorted(Comparator.comparing((Token x)->x.tokenDate).thenComparing(x->x.id)).toList());
  return m;
 }

 Token owned(Long fid,Long id){
  Token t=tr.findById(id).orElseThrow(()->new RuntimeException("Token not found"));
  if(!t.facilityId.equals(fid)) throw new RuntimeException("Not allowed");
  return t;
 }

 int counterOf(Token t){
  List<ServiceItem> l=sr.findBySector(t.sector).stream().sorted(Comparator.comparing(x->x.id)).toList();
  for(int i=0;i<l.size();i++) if(l.get(i).id.equals(t.serviceId)) return i+1;
  return 1;
 }

 // Calling a token: tell this patient it is their turn, and tell the next patient they are next
 Token start(Token t){
  t.status="CALLED"; t.counter=counterOf(t); t.calledAt=LocalDateTime.now(); tr.save(t);
  push(t,"PATIENT","CALLED","It's your turn! Please come to Counter "+t.counter+".");
  waiting(t.facilityId).stream().filter(x->t.serviceId.equals(x.serviceId)).findFirst()
   .ifPresent(nx->push(nx,"PATIENT","NEXT","You are next! Token "+t.tokenNo+" is being served now. Please be ready near the counter."));
  return t;
 }
 void activateNext(Long fid,Long serviceId){
  waiting(fid).stream().filter(x->serviceId.equals(x.serviceId)).findFirst().ifPresent(this::start);
 }

 public Token call(Long fid,Long id){
  Token t=owned(fid,id);
  if(!"WAITING".equals(t.status)) throw new RuntimeException("Token is not waiting");
  if(today(fid).stream().anyMatch(x->"CALLED".equals(x.status)&&t.serviceId.equals(x.serviceId)))
   throw new RuntimeException("Finish or skip the current "+t.serviceName+" token first");
  return start(t);
 }

 public Token finish(Long fid,Long id){
  Token t=owned(fid,id);
  if(!"CALLED".equals(t.status)) throw new RuntimeException("Token is not being served");
  t.status="DONE"; t.doneAt=LocalDateTime.now(); tr.save(t);
  activateNext(fid,t.serviceId);
  return t;
 }

 public Token skip(Long fid,Long id){
  Token t=owned(fid,id);
  boolean wasCalled="CALLED".equals(t.status);
  if(!wasCalled&&!"WAITING".equals(t.status)) throw new RuntimeException("Token is already closed");
  t.status="SKIPPED"; tr.save(t);
  if(wasCalled) activateNext(fid,t.serviceId);
  return t;
 }
 
	}
 
