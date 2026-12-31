package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "administrator_transfers")
public class AdministratorTransfer {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "previous_administrator_id")
  public User previousAdministrator;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "new_administrator_id")
  public User newAdministrator;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public AdministratorTransferStatus status = AdministratorTransferStatus.COMPLETED;

  @Column(name = "transferred_at", nullable = false)
  public Instant transferredAt = Instant.now();

  protected AdministratorTransfer() {}

  public AdministratorTransfer(User p, User n) {
    previousAdministrator = p;
    newAdministrator = n;
  }
}
