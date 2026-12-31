package com.smartdesk.service;

import com.smartdesk.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final SecretKey key;
  private final long accessMinutes;
  // Secrets that were once published in this repository; they must never be accepted again.
  private static final java.util.Set<String> KNOWN_PUBLIC_SECRETS =
      java.util.Set.of(
          "change-me-in-production-change-me-in-production-123456",
          "local-development-secret-change-before-production-123456789",
          "replace-with-a-random-secret-at-least-32-bytes-long");

  public JwtService(
      @Value("${app.jwt-secret:}") String secret,
      @Value("${app.access-minutes}") long accessMinutes) {
    if (secret == null
        || secret.getBytes(StandardCharsets.UTF_8).length < 32
        || KNOWN_PUBLIC_SECRETS.contains(secret)) {
      throw new IllegalStateException(
          "JWT_SECRET must be set to a private random value of at least 32 bytes (or run with the"
              + " dev profile for local development).");
    }
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.accessMinutes = accessMinutes;
  }

  public String issue(User u) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(u.getEmail())
        .claim("role", u.getRole().name())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(Duration.ofMinutes(accessMinutes))))
        .signWith(key)
        .compact();
  }

  public String subject(String token) {
    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
  }

  public Instant accessExpiry() {
    return Instant.now().plus(Duration.ofMinutes(accessMinutes));
  }
}
