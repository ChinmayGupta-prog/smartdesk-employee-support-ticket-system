package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  public User user;

  @Column(name = "token_hash", unique = true)
  public String tokenHash;

  @Column(name = "expires_at")
  public Instant expiresAt;

  public boolean revoked = false;

  @Column(name = "created_at")
  public Instant createdAt = Instant.now();

  protected RefreshToken() {}

  public RefreshToken(User u, String h, Instant e) {
    user = u;
    tokenHash = h;
    expiresAt = e;
  }
}
