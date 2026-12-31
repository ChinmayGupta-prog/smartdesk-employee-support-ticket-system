package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "status_history")
public class StatusHistory {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ticket_id")
  public Ticket ticket;

  @Enumerated(EnumType.STRING)
  @Column(name = "old_status")
  public TicketStatus oldStatus;

  @Enumerated(EnumType.STRING)
  @Column(name = "new_status")
  public TicketStatus newStatus;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "changed_by")
  public User changedBy;

  @Column(name = "changed_at")
  public Instant changedAt = Instant.now();

  protected StatusHistory() {}

  public StatusHistory(Ticket t, TicketStatus oldS, TicketStatus newS, User by) {
    ticket = t;
    oldStatus = oldS;
    newStatus = newS;
    changedBy = by;
  }
}
