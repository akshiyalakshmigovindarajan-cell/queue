package com.queue.queue;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")

public class ApiController {
	 final QueueService q; final FacilityRepo fr; final ServiceRepo sr;
	 public ApiController(QueueService q,FacilityRepo fr,ServiceRepo sr){this.q=q;this.fr=fr;this.sr=sr;}

	 @GetMapping("/district") public ResponseEntity<District> district(@RequestParam String pincode){
	  District d=q.district(pincode); return d==null?ResponseEntity.notFound().build():ResponseEntity.ok(d); }
	 @GetMapping("/facilities") public List<Facilities> facilities(@RequestParam(required=false) Long districtId,@RequestParam(required=false) String sector){
	  return districtId==null?fr.findAll():fr.findByDistrictIdAndSector(districtId,sector); }
	 @GetMapping("/services") public List<ServiceItem> services(@RequestParam String sector){ return sr.findBySector(sector); }
	 @PostMapping("/tokens") public Token book(@RequestBody Token t){ return q.book(t); }
	 @GetMapping("/tokens/{id}/status") public Map<String,Object> status(@PathVariable Long id){ return q.status(id); }
	 @GetMapping("/staff/queue") public Map<String,Object> queue(@RequestParam Long facilityId){ return q.staffView(facilityId); }
	 @PostMapping("/staff/call-next") public Object next(@RequestParam Long facilityId,@RequestParam int counter){
	  Token t=q.callNext(facilityId,counter); return t==null?Map.of("message","Queue is empty"):t; }
	 @ExceptionHandler(RuntimeException.class) public ResponseEntity<Map<String,String>> bad(RuntimeException e){
	  return ResponseEntity.badRequest().body(Map.of("message",String.valueOf(e.getMessage()))); }

}
