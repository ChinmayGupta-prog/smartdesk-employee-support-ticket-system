package com.smartdesk.service;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import jakarta.persistence.*;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountProvisioningService {
  private final UserRepository users;
  private final RoleChangeHistoryRepository histories;
  private final EntityManager entityManager;
  private final PasswordEncoder encoder;
  private final SecureRandom random = new SecureRandom();

  public AccountProvisioningService(
      UserRepository users,
      RoleChangeHistoryRepository histories,
      EntityManager entityManager,
      PasswordEncoder encoder) {
    this.users = users;
    this.histories = histories;
    this.entityManager = entityManager;
    this.encoder = encoder;
  }

  @Transactional
  public ProvisionResponse provision(ProvisionRequest request) {
    User admin = currentAdmin();
    if (request.role() != Role.EMPLOYEE && request.role() != Role.SUPPORT_AGENT) {
      throw new IllegalArgumentException(
          "Only employee or support-agent accounts can be provisioned");
    }
    if (request.fullName() == null
        || request.fullName().isBlank()
        || request.email() == null
        || request.email().isBlank()
        || request.department() == null
        || request.department().isBlank()) {
      throw new IllegalArgumentException("Name, email, and department are required");
    }
    if (users.existsByEmailIgnoreCase(request.email().trim())) {
      throw new IllegalArgumentException("Email is already registered");
    }
    long sequence =
        ((Number)
                entityManager
                    .createNativeQuery("select nextval('employee_id_sequence')")
                    .getSingleResult())
            .longValue();
    String employeeId =
        "EMP-" + Year.now(ZoneOffset.UTC).getValue() + "-" + String.format("%04d", sequence);
    String code = String.format("%06d", random.nextInt(1_000_000));
    Instant expiry = Instant.now().plus(Duration.ofHours(24));
    User user =
        User.pending(
            request.fullName().trim(),
            employeeId,
            request.department().trim(),
            request.email().trim(),
            request.role(),
            admin,
            encoder.encode(code),
            expiry);
    users.save(user);
    return new ProvisionResponse(UserView.of(user), code, expiry);
  }

  @Transactional
  public ProvisionResponse regenerate(Long id) {
    currentAdmin();
    User user = users.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found"));
    if (user.accountState != AccountState.PENDING_ACTIVATION) {
      throw new IllegalArgumentException("Only pending accounts can receive a new activation code");
    }
    String code = String.format("%06d", random.nextInt(1_000_000));
    Instant expiry = Instant.now().plus(Duration.ofHours(24));
    user.replaceActivationCode(encoder.encode(code), expiry);
    return new ProvisionResponse(UserView.of(user), code, expiry);
  }

  @Transactional
  public UserView promote(Long id) {
    User admin = currentAdmin();
    User user = users.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found"));
    if (user.role != Role.EMPLOYEE || user.accountState != AccountState.ACTIVE) {
      throw new IllegalArgumentException("Only active employees can be promoted");
    }
    user.promoteToSupportAgent();
    histories.save(new RoleChangeHistory(user, Role.EMPLOYEE, Role.SUPPORT_AGENT, admin));
    return UserView.of(user);
  }

  @Transactional(readOnly = true)
  public List<RoleChangeView> history(Long id) {
    currentAdmin();
    return histories.findByUserIdOrderByChangedAtDesc(id).stream().map(RoleChangeView::of).toList();
  }

  private User currentAdmin() {
    User user =
        users
            .findByEmailIgnoreCase(SecurityContextHolder.getContext().getAuthentication().getName())
            .orElseThrow(() -> new AccessDeniedException("Administrator required"));
    if (user.role != Role.ADMIN || !user.active) {
      throw new AccessDeniedException("Administrator required");
    }
    return user;
  }
}
