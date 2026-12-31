package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @Column(name = "full_name", nullable = false)
  public String fullName;

  @Column(name = "employee_id", nullable = false, unique = true)
  public String employeeId;

  @Column public String department;

  @Column(nullable = false)
  public String email;

  @Column(name = "password_hash")
  public String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public Role role;

  @Column(nullable = false)
  public boolean active = true;

  @Enumerated(EnumType.STRING)
  @Column(name = "account_state", nullable = false)
  public AccountState accountState = AccountState.ACTIVE;

  @Column(name = "activation_code_hash")
  public String activationCodeHash;

  @Column(name = "activation_code_expires_at")
  public Instant activationCodeExpiresAt;

  @Column(name = "activated_at")
  Instant activatedAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "created_by")
  User createdBy;

  @Enumerated(EnumType.STRING)
  @Column(name = "administrator_state")
  public AdministratorState administratorState;

  @Column(name = "created_at", nullable = false)
  Instant createdAt = Instant.now();

  protected User() {}

  public User(
      String fullName,
      String employeeId,
      String department,
      String email,
      String passwordHash,
      Role role) {
    this.fullName = fullName;
    this.employeeId = employeeId;
    this.department = department;
    this.email = email.toLowerCase();
    this.passwordHash = passwordHash;
    this.role = role;
    if (role == Role.ADMIN) {
      administratorState = AdministratorState.ACTIVE;
    }
  }

  public static User pending(
      String fullName,
      String employeeId,
      String department,
      String email,
      Role role,
      User createdBy,
      String codeHash,
      Instant expiresAt) {
    User u = new User(fullName, employeeId, department, email, null, role);
    u.active = false;
    u.accountState = AccountState.PENDING_ACTIVATION;
    u.createdBy = createdBy;
    u.activationCodeHash = codeHash;
    u.activationCodeExpiresAt = expiresAt;
    return u;
  }

  public Long getId() {
    return id;
  }

  public void setId(Long value) {
    id = value;
  }

  public String getFullName() {
    return fullName;
  }

  public String getEmployeeId() {
    return employeeId;
  }

  public String getDepartment() {
    return department;
  }

  public String getEmail() {
    return email;
  }

  public Role getRole() {
    return role;
  }

  public boolean isActive() {
    return active;
  }

  public AdministratorState getAdministratorState() {
    return administratorState;
  }

  public AccountState getAccountState() {
    return accountState;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public Instant getActivationCodeExpiresAt() {
    return activationCodeExpiresAt;
  }

  public String getActivationCodeHash() {
    return activationCodeHash;
  }

  public User getCreatedBy() {
    return createdBy;
  }

  public void activate() {
    active = true;
    accountState = AccountState.ACTIVE;
  }

  public void deactivate() {
    active = false;
    accountState = AccountState.DISABLED;
  }

  public void markPendingAdministrator() {
    active = false;
    administratorState = AdministratorState.PENDING;
  }

  public void activateAdministrator() {
    active = true;
    administratorState = AdministratorState.ACTIVE;
  }

  public void markFormerAdministrator() {
    active = false;
    administratorState = AdministratorState.FORMER;
  }

  public void replaceActivationCode(String hash, Instant expiresAt) {
    activationCodeHash = hash;
    activationCodeExpiresAt = expiresAt;
  }

  public void completeActivation(String hash) {
    passwordHash = hash;
    activationCodeHash = null;
    activationCodeExpiresAt = null;
    activatedAt = Instant.now();
    activate();
  }

  public void promoteToSupportAgent() {
    role = Role.SUPPORT_AGENT;
  }
}
