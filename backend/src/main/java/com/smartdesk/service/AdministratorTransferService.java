package com.smartdesk.service;

import com.smartdesk.dto.AdministratorTransferView;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdministratorTransferService {
  private final UserRepository users;
  private final RefreshTokenRepository refreshTokens;
  private final AdministratorTransferRepository transfers;

  public AdministratorTransferService(
      UserRepository users,
      RefreshTokenRepository refreshTokens,
      AdministratorTransferRepository transfers) {
    this.users = users;
    this.refreshTokens = refreshTokens;
    this.transfers = transfers;
  }

  @Transactional
  public AdministratorTransferView transfer(Long successorId) {
    User actor =
        users
            .findByEmailIgnoreCase(SecurityContextHolder.getContext().getAuthentication().getName())
            .orElseThrow(() -> new AccessDeniedException("Administrator required"));
    if (actor.role != Role.ADMIN || !actor.active) {
      throw new AccessDeniedException("Active administrator required");
    }
    if (actor.id.equals(successorId)) {
      throw new IllegalArgumentException("Choose a different successor administrator");
    }

    List<User> locked = users.lockAllById(List.of(actor.id, successorId));
    User current =
        locked.stream()
            .filter(u -> u.id.equals(actor.id))
            .findFirst()
            .orElseThrow(() -> new AccessDeniedException("Administrator required"));
    User successor =
        locked.stream()
            .filter(u -> u.id.equals(successorId))
            .findFirst()
            .orElseThrow(() -> new EntityNotFoundException("Successor administrator not found"));

    if (!current.active || current.role != Role.ADMIN) {
      throw new AccessDeniedException("Administrator control has already changed");
    }
    if (successor.role != Role.ADMIN) {
      throw new IllegalArgumentException("Successor must be an administrator account");
    }
    if (successor.active || successor.administratorState != AdministratorState.PENDING) {
      throw new IllegalArgumentException("Successor must be a pending administrator account");
    }

    successor.activateAdministrator();
    current.markFormerAdministrator();
    refreshTokens.revokeAll(current.id);
    return AdministratorTransferView.of(
        transfers.save(new AdministratorTransfer(current, successor)));
  }

  @Transactional(readOnly = true)
  public List<AdministratorTransferView> history() {
    return transfers.findAllByOrderByTransferredAtDesc().stream()
        .map(AdministratorTransferView::of)
        .toList();
  }
}
