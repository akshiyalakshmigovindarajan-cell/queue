package com.queue.queue;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {
	private final SecretKey key=Keys.hmacShaKeyFor("queue-ease-secret-key-change-me-1234567890".getBytes());
	 public String create(Receptionist r){
	  return Jwts.builder().subject(r.email).claim("domain",r.domain).claim("facilityId",r.facilityId)
	   .expiration(new Date(System.currentTimeMillis()+8*3600*1000L)).signWith(key).compact();   // valid 8 hours
	 }
	 public Claims parse(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload(); }
	}

