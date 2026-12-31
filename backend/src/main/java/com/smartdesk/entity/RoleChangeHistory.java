package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "role_change_history")
public class RoleChangeHistory {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  public User user;

  @Enumerated(EnumType.STRING)
  @Column(name = "old_role")
  public Role oldRole;

  @Enumerated(EnumType.STRING)
  @Column(name = "new_role")
  public Role newRole;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "changed_by")
  public User changedBy;

  @Column(name = "changed_at")
  public Instant changedAt = Instant.now();

  protected RoleChangeHistory() {}

  public RoleChangeHistory(User u, Role o, Role n, User by) {
    user = u;
    oldRole = o;
    newRole = n;
    changedBy = by;
  }
}
