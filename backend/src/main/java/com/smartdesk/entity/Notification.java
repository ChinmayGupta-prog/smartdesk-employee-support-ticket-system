package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  public User user;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ticket_id")
  public Ticket ticket;

  @Column(nullable = false)
  public String message;

  @Column(name = "is_read")
  public boolean read = false;

  @Column(name = "created_at")
  public Instant createdAt = Instant.now();

  protected Notification() {}

  public Notification(User u, Ticket t, String m) {
    user = u;
    ticket = t;
    message = m;
  }
}
