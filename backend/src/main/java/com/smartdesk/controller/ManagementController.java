package com.smartdesk.controller;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.*;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
class ManagementController {
  private final UserRepository users;
  private final CategoryRepository categories;
  private final PasswordEncoder encoder;
  private final AdministratorTransferService administratorTransfers;
  private final AccountProvisioningService provisioning;
  private final RefreshTokenRepository refreshTokens;

  ManagementController(
      UserRepository u,
      CategoryRepository c,
      PasswordEncoder e,
      AdministratorTransferService transfers,
      AccountProvisioningService provisioning,
      RefreshTokenRepository refreshTokens) {
    users = u;
    categories = c;
    encoder = e;
    administratorTransfers = transfers;
    this.provisioning = provisioning;
    this.refreshTokens = refreshTokens;
  }

  @GetMapping("/categories")
  List<CategoryView> categories() {
    return categories.findByActiveTrueOrderByName().stream().map(CategoryView::of).toList();
  }

  @GetMapping("/users")
  @PreAuthorize("hasRole('ADMIN')")
  Page<UserView> users(@PageableDefault(size = 20, sort = "fullName") Pageable p) {
    return users.findAll(p).map(UserView::of);
  }

  @GetMapping("/users/agents")
  @PreAuthorize("hasRole('ADMIN')")
  List<UserView> agents() {
    return users.findByRoleAndActiveTrue(Role.SUPPORT_AGENT).stream().map(UserView::of).toList();
  }

  @PostMapping("/users")
  @PreAuthorize("hasRole('ADMIN')")
  @Transactional
  UserView create(@Valid @RequestBody AdminUserRequest r) {
    if (r.role() != Role.ADMIN) {
      throw new IllegalArgumentException(
          "Use account provisioning for employees and support agents");
    }
    if (users.existsByEmailIgnoreCase(r.email()) || users.existsByEmployeeId(r.employeeId())) {
      throw new IllegalArgumentException("Email or employee ID already exists");
    }
    if (r.role() == Role.SUPPORT_AGENT && (r.department() == null || r.department().isBlank())) {
      throw new IllegalArgumentException("Department is required for support agents");
    }
    String department = r.role() == Role.ADMIN ? null : r.department().trim();
    User user =
        new User(
            r.fullName().trim(),
            r.employeeId().trim(),
            department,
            r.email(),
            encoder.encode(r.password()),
            r.role());
    if (r.role() == Role.ADMIN) {
      user.markPendingAdministrator();
    }
    return UserView.of(users.save(user));
  }

  @PatchMapping("/users/{id}/active")
  @PreAuthorize("hasRole('ADMIN')")
  @Transactional
  UserView active(@PathVariable Long id, @RequestBody ActiveRequest r) {
    User u = users.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found"));
    if (u.role == Role.ADMIN) {
      throw new IllegalArgumentException(
          "Administrator access can only change through a control transfer");
    }
    if (u.accountState == AccountState.PENDING_ACTIVATION) {
      throw new IllegalArgumentException("Pending accounts must be activated by their owner");
    }
    if (r.active()) {
      u.activate();
    } else {
      u.deactivate();
    }
    // Also on enable, so a login that slipped in while the account was being disabled cannot come
    // back to life.
    refreshTokens.revokeAll(id);
    return UserView.of(u);
  }

  @PostMapping("/users/provision")
  @PreAuthorize("hasRole('ADMIN')")
  ProvisionResponse provision(@Valid @RequestBody ProvisionRequest request) {
    return provisioning.provision(request);
  }

  @PostMapping("/users/{id}/activation-code")
  @PreAuthorize("hasRole('ADMIN')")
  ProvisionResponse activationCode(@PathVariable Long id) {
    return provisioning.regenerate(id);
  }

  @PatchMapping("/users/{id}/promote")
  @PreAuthorize("hasRole('ADMIN')")
  UserView promote(@PathVariable Long id) {
    return provisioning.promote(id);
  }

  @GetMapping("/users/{id}/role-history")
  @PreAuthorize("hasRole('ADMIN')")
  List<RoleChangeView> roleHistory(@PathVariable Long id) {
    return provisioning.history(id);
  }

  @PostMapping("/admin-transfers")
  @PreAuthorize("hasRole('ADMIN')")
  AdministratorTransferView transfer(@Valid @RequestBody AdministratorTransferRequest request) {
    return administratorTransfers.transfer(request.successorAdministratorId());
  }

  @GetMapping("/admin-transfers")
  @PreAuthorize("hasRole('ADMIN')")
  List<AdministratorTransferView> transferHistory() {
    return administratorTransfers.history();
  }

  @PostMapping("/categories")
  @PreAuthorize("hasRole('ADMIN')")
  CategoryView category(@Valid @RequestBody CategoryRequest r) {
    return CategoryView.of(categories.save(new Category(r.name().trim())));
  }
}
