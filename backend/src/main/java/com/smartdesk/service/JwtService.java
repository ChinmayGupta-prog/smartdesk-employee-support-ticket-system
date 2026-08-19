package com.smartdesk.service;
import com.smartdesk.entity.User;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Date;

@Service
public class JwtService {
  private final SecretKey key;
  private final long accessMinutes;
  public JwtService(@Value("${app.jwt-secret}") String secret,@Value("${app.access-minutes}") long accessMinutes){
    this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.accessMinutes=accessMinutes;
  }
  public String issue(User u){
    Instant now=Instant.now();
    return Jwts.builder().subject(u.getEmail()).claim("role",u.getRole().name()).issuedAt(Date.from(now))
      .expiration(Date.from(now.plus(Duration.ofMinutes(accessMinutes)))).signWith(key).compact();
  }
  public String subject(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
  public Instant accessExpiry(){return Instant.now().plus(Duration.ofMinutes(accessMinutes));}
}
