package com.queue.queue;
import io.jsonwebtoken.Claims;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component
public class JwtFilter extends OncePerRequestFilter{
	final JwtUtil jwt;
	 public JwtFilter(JwtUtil jwt){this.jwt=jwt;}
	 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
	  String h=req.getHeader("Authorization");
	  if(h!=null&&h.startsWith("Bearer ")){
	   try{
	    Claims c=jwt.parse(h.substring(7));
	    Staff s=new Staff(c.getSubject(),c.get("domain",String.class),((Number)c.get("facilityId")).longValue());
	    SecurityContextHolder.getContext().setAuthentication(
	     new UsernamePasswordAuthenticationToken(s,null,List.of(new SimpleGrantedAuthority("ROLE_RECEPTIONIST"))));
	   }catch(Exception e){ /* bad or expired pass: stay logged out */ }
	  }
	  chain.doFilter(req,res);
	 }
	}

