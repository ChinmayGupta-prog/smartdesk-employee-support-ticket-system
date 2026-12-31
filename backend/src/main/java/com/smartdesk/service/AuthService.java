package com.smartdesk.service;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  private final UserRepository users;
  private final RefreshTokenRepository tokens;
  private final PasswordEncoder encoder;
  private final JwtService jwt;
  private final long refreshDays;
  private final SecureRandom random = new SecureRandom();
  private final AttemptLimiter limiter;

  public AuthService(
      UserRepository u,
      RefreshTokenRepository t,
      PasswordEncoder e,
      JwtService j,
      @Value("${app.refresh-days}") long d,
      AttemptLimiter l) {
    users = u;
    tokens = t;
    encoder = e;
    jwt = j;
    refreshDays = d;
    limiter = l;
  }

  @Transactional
  public AuthResponse login(LoginRequest r) {
    String key = "login:" + r.email().trim().toLowerCase();
    limiter.check(key);
    User u = users.findByEmailIgnoreCase(r.email().trim()).orElse(null);
    if (u == null || !u.active || !encoder.matches(r.password(), u.passwordHash)) {
      limiter.failure(key);
      throw new BadCredentialsException("Invalid email or password");
    }
    limiter.success(key);
    return session(u);
  }

  @Transactional
  public AuthResponse activate(ActivateRequest r) {
    if (!r.password().equals(r.confirmPassword())) {
      throw new IllegalArgumentException("Passwords do not match");
    }
    String key =
        "activate:" + r.employeeId().trim().toLowerCase() + "|" + r.email().trim().toLowerCase();
    limiter.check(key);
    User u =
        users
            .findByEmployeeIdAndEmailIgnoreCase(r.employeeId().trim(), r.email().trim())
            .orElse(null);
    if (u == null
        || u.accountState != AccountState.PENDING_ACTIVATION
        || u.activationCodeExpiresAt == null
        || u.activationCodeExpiresAt.isBefore(Instant.now())
        || !activationCodeMatches(r.activationCode().trim(), u.activationCodeHash)) {
      limiter.failure(key);
      throw new BadCredentialsException("Invalid or expired activation details");
    }
    limiter.success(key);
    u.completeActivation(encoder.encode(r.password()));
    return session(u);
  }

  @Transactional
  public AuthResponse refresh(String raw) {
    RefreshToken old =
        tokens
            .findByTokenHashAndRevokedFalse(hash(raw))
            .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
    if (old.expiresAt.isBefore(Instant.now()) || !old.user.isActive()) {
      throw new BadCredentialsException("Invalid refresh token");
    }
    if (tokens.useOnce(old.id) != 1) {
      throw new BadCredentialsException("Invalid refresh token");
    }
    return session(old.user);
  }

  @Transactional
  public void logout(String raw) {
    tokens.findByTokenHashAndRevokedFalse(hash(raw)).ifPresent(t -> t.revoked = true);
  }

  private AuthResponse session(User u) {
    byte[] bytes = new byte[48];
    random.nextBytes(bytes);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    tokens.save(new RefreshToken(u, hash(raw), Instant.now().plus(Duration.ofDays(refreshDays))));
    return new AuthResponse(jwt.issue(u), raw, jwt.accessExpiry(), UserView.of(u));
  }

  private String hash(String value) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private boolean activationCodeMatches(String rawCode, String storedHash) {
    if (storedHash == null) {
      return false;
    }
    if (storedHash.startsWith("$2")) {
      return encoder.matches(rawCode, storedHash);
    }
    return MessageDigest.isEqual(
        hash(rawCode).getBytes(StandardCharsets.UTF_8),
        storedHash.getBytes(StandardCharsets.UTF_8));
  }
}
