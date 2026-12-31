package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assignment_history")
public class AssignmentHistory {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ticket_id")
  public Ticket ticket;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "agent_id")
  public User agent;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "assigned_by")
  public User assignedBy;

  @Column(name = "assigned_at")
  public Instant assignedAt = Instant.now();

  protected AssignmentHistory() {}

  public AssignmentHistory(Ticket t, User a, User by) {
    ticket = t;
    agent = a;
    assignedBy = by;
  }
}
