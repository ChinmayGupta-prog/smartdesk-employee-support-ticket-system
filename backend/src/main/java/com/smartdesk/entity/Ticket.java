package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(name = "ticket_number", unique = true)
  public String ticketNumber;

  @Column(nullable = false)
  public String title;

  @Column(nullable = false, columnDefinition = "text")
  public String description;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public Priority priority;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public TicketStatus status = TicketStatus.OPEN;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "category_id")
  public Category category;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "employee_id")
  public User employee;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "assigned_agent_id")
  public User assignedAgent;

  @Column(columnDefinition = "text")
  public String resolution;

  @Version long version;

  @Column(name = "created_at")
  public Instant createdAt = Instant.now();

  @Column(name = "updated_at")
  public Instant updatedAt = Instant.now();

  @Column(name = "resolved_at")
  public Instant resolvedAt;

  @Column(name = "closed_at")
  public Instant closedAt;

  protected Ticket() {}

  public Ticket(
      String title, String description, Priority priority, Category category, User employee) {
    this.title = title;
    this.description = description;
    this.priority = priority;
    this.category = category;
    this.employee = employee;
  }

  public Long getId() {
    return id;
  }

  public String getTicketNumber() {
    return ticketNumber;
  }

  public void setTicketNumber(String value) {
    ticketNumber = value;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public Priority getPriority() {
    return priority;
  }

  public TicketStatus getStatus() {
    return status;
  }

  public void setStatus(TicketStatus value) {
    status = value;
  }

  public Category getCategory() {
    return category;
  }

  public User getEmployee() {
    return employee;
  }

  public User getAssignedAgent() {
    return assignedAgent;
  }

  public void setAssignedAgent(User value) {
    assignedAgent = value;
  }

  public String getResolution() {
    return resolution;
  }

  public void setResolution(String value) {
    resolution = value;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant value) {
    updatedAt = value;
  }

  public Instant getResolvedAt() {
    return resolvedAt;
  }

  public void setResolvedAt(Instant value) {
    resolvedAt = value;
  }

  public Instant getClosedAt() {
    return closedAt;
  }

  public void setClosedAt(Instant value) {
    closedAt = value;
  }
}
