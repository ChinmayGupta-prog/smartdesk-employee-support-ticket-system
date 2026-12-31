package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.smartdesk.dto.RoleChangeView;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.TicketService;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * A Hibernate lazy proxy is a subclass whose own fields stay empty (null / false) until a getter is
 * called. A Mockito subclass mock behaves the same way, so it reproduces the problem without a
 * database.
 */
class LazyProxyAccessTest {
  private final TicketRepository tickets = mock(TicketRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final TicketService service =
      new TicketService(
          tickets,
          users,
          mock(CategoryRepository.class),
          mock(CommentRepository.class),
          mock(AssignmentHistoryRepository.class),
          mock(StatusHistoryRepository.class),
          mock(NotificationRepository.class),
          mock(AttachmentRepository.class));

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  private static User real(Long id, Role role) {
    User u = new User("User " + id, "EMP-" + id, "IT", "user" + id + "@example.com", "hash", role);
    u.setId(id);
    return u;
  }

  private static User proxyOf(User real) {
    User p = mock(User.class);
    when(p.getId()).thenReturn(real.getId());
    when(p.getRole()).thenReturn(real.getRole());
    when(p.isActive()).thenReturn(real.isActive());
    when(p.getEmail()).thenReturn(real.getEmail());
    when(p.getFullName()).thenReturn(real.getFullName());
    return p;
  }

  private void authenticate(User actor) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(actor.getEmail(), null));
    when(users.findByEmailIgnoreCase(actor.getEmail())).thenReturn(Optional.of(actor));
  }

  @Test
  void assigningTicketToItsCurrentAgentWorksWhenAgentIsALazyProxy() {
    User admin = real(3L, Role.ADMIN),
        employee = real(1L, Role.EMPLOYEE),
        agent = real(2L, Role.SUPPORT_AGENT);
    User agentProxy = proxyOf(agent);
    Ticket t = new Ticket("Printer", "Offline", Priority.MEDIUM, new Category("IT"), employee);
    t.id = 10L;
    t.ticketNumber = "SD-1";
    t.status = TicketStatus.ASSIGNED;
    t.assignedAgent = agentProxy;
    when(tickets.findById(10L)).thenReturn(Optional.of(t));
    when(users.findById(2L))
        .thenReturn(
            Optional.of(agentProxy)); // same instance Hibernate already holds for the ticket
    authenticate(admin);
    assertThatCode(() -> service.assign(10L, 2L)).doesNotThrowAnyException();
    assertThat(t.assignedAgent).isSameAs(agentProxy);
  }

  @Test
  void ticketAccessIsStillCheckedWhenTheCurrentUserIsALazyProxy() {
    User owner = real(1L, Role.EMPLOYEE), other = real(5L, Role.EMPLOYEE);
    User otherProxy = proxyOf(other);
    Ticket t = new Ticket("Printer", "Offline", Priority.MEDIUM, new Category("IT"), owner);
    t.id = 10L;
    authenticate(otherProxy);
    assertThatThrownBy(() -> service.authorize(t)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void roleChangeHistoryShowsWhoMadeTheChangeWhenUserIsALazyProxy() {
    User admin = real(3L, Role.ADMIN);
    var h =
        new RoleChangeHistory(
            real(1L, Role.EMPLOYEE), Role.EMPLOYEE, Role.SUPPORT_AGENT, proxyOf(admin));
    assertThat(RoleChangeView.of(h).changedBy()).isEqualTo("User 3");
  }
}
