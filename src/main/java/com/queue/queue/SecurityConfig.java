package com.queue.queue;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
	@Bean public PasswordEncoder encoder(){ return new BCryptPasswordEncoder(); }
	 @Bean public SecurityFilterChain chain(HttpSecurity http,JwtFilter jwt) throws Exception {
	  http.csrf(c->c.disable())
	   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
	   .authorizeHttpRequests(a->a.requestMatchers("/api/staff/**","/api/tokens/*/cancel-by-receptionist").hasRole("RECEPTIONIST").anyRequest().permitAll())
	   .addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class);
	  return http.build();
	 }
	}