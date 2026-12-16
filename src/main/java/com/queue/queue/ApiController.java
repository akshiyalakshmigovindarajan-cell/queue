package com.queue.queue;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class ApiController {
	 final QueueService q; final FacilityRepo fr; final ServiceRepo sr;
	 public ApiController(QueueService q,FacilityRepo fr,ServiceRepo sr){this.q=q;this.fr=fr;this.sr=sr;}

	 // ----- public (patient / customer) -----
	 @GetMapping("/district") public ResponseEntity<District> district(@RequestParam String pincode){
	  District d=q.district(pincode); return d==null?ResponseEntity.notFound().build():ResponseEntity.ok(d); }
	 @GetMapping("/facilities") public List<Facilities> facilities(@RequestParam(required=false) Long districtId,@RequestParam(required=false) String sector){
	  return districtId==null?fr.findAll():fr.findByDistrictIdAndSector(districtId,sector); }
	 @GetMapping("/services") public List<ServiceItem> services(@RequestParam String sector){ return sr.findBySector(sector); }
	 @PostMapping("/tokens") public Token book(@RequestBody Token t){ return q.book(t); }
	 @GetMapping("/tokens/{id}/status") public Map<String,Object> status(@PathVariable Long id){ return q.status(id); }

	 // ----- receptionist only (login required) -----
	 @GetMapping("/staff/queue") public Map<String,Object> queue(@AuthenticationPrincipal Staff s){ return q.staffView(s.facilityId()); }
	 @PostMapping("/staff/call/{id}") public Token call(@PathVariable Long id,@AuthenticationPrincipal Staff s){ return q.call(s.facilityId(),id); }
	 @PostMapping("/staff/finish/{id}") public Token finish(@PathVariable Long id,@AuthenticationPrincipal Staff s){ return q.finish(s.facilityId(),id); }
	 @PostMapping("/staff/skip/{id}") public Token skip(@PathVariable Long id,@AuthenticationPrincipal Staff s){ return q.skip(s.facilityId(),id); }
	 @PostMapping("/staff/cancel-by-receptionist/{id}") public Token cancelByReceptionist(@PathVariable Long id,@RequestBody Map<String,String> b,@AuthenticationPrincipal Staff s){ return q.cancelByReceptionist(s.facilityId(),id,b.get("reason"),b.get("cancelType")); }
	 @PostMapping("/staff/walkin") public Token walkin(@RequestBody Token t,@AuthenticationPrincipal Staff s){ t.facilityId=s.facilityId(); return q.book(t); }
	 @PostMapping("/tokens/{id}/cancel") public Token cancel(@PathVariable Long id,@RequestBody Map<String,String> b){ return q.cancel(id,b.get("phone")); }
	 @ExceptionHandler(RuntimeException.class) public ResponseEntity<Map<String,String>> bad(RuntimeException e){
	  return ResponseEntity.badRequest().body(Map.of("message",String.valueOf(e.getMessage()))); 
	   }
	
}
