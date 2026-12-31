package com.smartdesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.smartdesk.dto.AdministratorTransferView;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.AdministratorTransferService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class AdministratorTransferServiceTest {
  private final UserRepository users = mock(UserRepository.class);
  private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
  private final AdministratorTransferRepository transfers =
      mock(AdministratorTransferRepository.class);
  private final AdministratorTransferService service =
      new AdministratorTransferService(users, tokens, transfers);

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void transferActivatesSuccessorDeactivatesCurrentAndRevokesSessions() {
    User current = user(1L, "Current Admin", "current@smartdesk.local", Role.ADMIN);
    User successor = user(2L, "New Admin", "new@smartdesk.local", Role.ADMIN);
    successor.markPendingAdministrator();
    authenticate(current.email);
    when(users.findByEmailIgnoreCase(current.email)).thenReturn(Optional.of(current));
    when(users.lockAllById(List.of(1L, 2L))).thenReturn(List.of(current, successor));
    when(transfers.save(any()))
        .thenAnswer(invocation -> {
          AdministratorTransfer transfer = invocation.getArgument(0);
          transfer.id = 10L;
          return transfer;
        });

    AdministratorTransferView result = service.transfer(2L);

    assertThat(current.isActive()).isFalse();
    assertThat(current.getAdministratorState()).isEqualTo(AdministratorState.FORMER);
    assertThat(successor.isActive()).isTrue();
    assertThat(successor.getAdministratorState()).isEqualTo(AdministratorState.ACTIVE);
    assertThat(result.previousAdministrator().id()).isEqualTo(1L);
    assertThat(result.newAdministrator().id()).isEqualTo(2L);
    verify(tokens).revokeAll(1L);
  }

  @Test
  void transferRejectsNonAdministratorWithoutChangingCurrent() {
    User current = user(1L, "Current Admin", "current@smartdesk.local", Role.ADMIN);
    User employee = user(2L, "Employee", "employee@smartdesk.local", Role.EMPLOYEE);
    employee.deactivate();
    authenticate(current.email);
    when(users.findByEmailIgnoreCase(current.email)).thenReturn(Optional.of(current));
    when(users.lockAllById(List.of(1L, 2L))).thenReturn(List.of(current, employee));

    assertThatThrownBy(() -> service.transfer(2L))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Successor must be an administrator");
    assertThat(current.isActive()).isTrue();
    verifyNoInteractions(tokens, transfers);
  }

  @Test
  void transferRejectsFormerAdministrator() {
    User current = user(1L, "Current Admin", "current@smartdesk.local", Role.ADMIN);
    User former = user(2L, "Former Admin", "former@smartdesk.local", Role.ADMIN);
    former.markFormerAdministrator();
    authenticate(current.email);
    when(users.findByEmailIgnoreCase(current.email)).thenReturn(Optional.of(current));
    when(users.lockAllById(List.of(1L, 2L))).thenReturn(List.of(current, former));

    assertThatThrownBy(() -> service.transfer(2L))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("pending administrator");
    assertThat(current.isActive()).isTrue();
    verifyNoInteractions(tokens, transfers);
  }

  private static User user(Long id, String name, String email, Role role) {
    User user = new User(name, "ID-" + id, "IT", email, "hash", role);
    user.setId(id);
    return user;
  }

  private static void authenticate(String email) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(email, null));
  }
}
