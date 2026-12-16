package com.queue.queue;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/auth")
public class AuthController {
	final ReceptionistRepo rr; final PasswordEncoder pe; final JwtUtil jwt;
	 public AuthController(ReceptionistRepo rr,PasswordEncoder pe,JwtUtil jwt){this.rr=rr;this.pe=pe;this.jwt=jwt;}
	 @PostMapping("/login")
	 public ResponseEntity<?> login(@RequestBody Map<String,String> b){
	  Receptionist r=rr.findByEmail(b.getOrDefault("email","").trim().toLowerCase()).orElse(null);
	  if(r==null||!pe.matches(b.getOrDefault("password",""),r.password))
	   return ResponseEntity.status(401).body(Map.of("message","Invalid email or password"));
	  return ResponseEntity.ok(Map.of("token",jwt.create(r),"name",r.name,"domain",r.domain,"branch",r.branch));
	 }
}
