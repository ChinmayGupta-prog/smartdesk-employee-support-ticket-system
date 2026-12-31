package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.TicketService;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class TicketAuthorizationTest {
  private final UserRepository users = mock(UserRepository.class);
  private final TicketService service =
      new TicketService(
          mock(TicketRepository.class),
          users,
          mock(CategoryRepository.class),
          mock(CommentRepository.class),
          mock(AssignmentHistoryRepository.class),
          mock(StatusHistoryRepository.class),
          mock(NotificationRepository.class),
          mock(AttachmentRepository.class));
  // Like a Hibernate lazy proxy, this exposes relationships through getters,
  // while directly reading its public fields yields null.
  private final Ticket ticket = mock(Ticket.class);

  // Every ticket has a creator; by default it is someone other than the user under test.
  @BeforeEach
  void ticketHasACreator() {
    when(ticket.getEmployee()).thenReturn(user(99L, Role.EMPLOYEE));
  }

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void ownerCanAccessLazyTicket() {
    User owner = authenticate(Role.EMPLOYEE);
    when(ticket.getEmployee()).thenReturn(owner);
    assertThatCode(() -> service.authorize(ticket)).doesNotThrowAnyException();
  }

  @Test
  void otherEmployeeCannotAccessLazyTicket() {
    authenticate(Role.EMPLOYEE);
    when(ticket.getEmployee()).thenReturn(user(2L, Role.EMPLOYEE));
    assertThatThrownBy(() -> service.authorize(ticket)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void assignedAgentCanAccessLazyTicket() {
    User agent = authenticate(Role.SUPPORT_AGENT);
    when(ticket.getAssignedAgent()).thenReturn(agent);
    assertThatCode(() -> service.authorize(ticket)).doesNotThrowAnyException();
  }

  @Test
  void otherAgentCannotAccessLazyTicket() {
    authenticate(Role.SUPPORT_AGENT);
    when(ticket.getAssignedAgent()).thenReturn(user(2L, Role.SUPPORT_AGENT));
    assertThatThrownBy(() -> service.authorize(ticket)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void agentCannotAccessUnassignedTicket() {
    authenticate(Role.SUPPORT_AGENT);
    assertThatThrownBy(() -> service.authorize(ticket)).isInstanceOf(AccessDeniedException.class);
  }

  private User authenticate(Role role) {
    User actor = user(1L, role);
    when(users.findByEmailIgnoreCase(actor.email)).thenReturn(Optional.of(actor));
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(actor.email, null));
    return actor;
  }

  private User user(Long id, Role role) {
    User user = new User("QA user", "QA-" + id, "IT", "qa" + id + "@smartdesk.local", "hash", role);
    user.setId(id);
    return user;
  }
}
