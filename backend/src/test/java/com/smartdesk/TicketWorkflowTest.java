package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import com.smartdesk.dto.TransitionRequest;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.TicketService;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class TicketWorkflowTest {
  private final TicketRepository tickets = mock(TicketRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final StatusHistoryRepository statuses = mock(StatusHistoryRepository.class);
  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final TicketService service =
      new TicketService(
          tickets,
          users,
          mock(CategoryRepository.class),
          mock(CommentRepository.class),
          mock(AssignmentHistoryRepository.class),
          statuses,
          notifications,
          mock(AttachmentRepository.class));
  private final User employee = user(1L, Role.EMPLOYEE);
  private final User agent = user(2L, Role.SUPPORT_AGENT);
  private Ticket ticket;

  @BeforeEach
  void setUp() {
    Category category = new Category("IT");
    category.id = 1L;
    ticket = new Ticket("Printer offline", "Cannot print", Priority.MEDIUM, category, employee);
    ticket.id = 10L;
    ticket.ticketNumber = "SD-TEST-000010";
    ticket.assignedAgent = agent;
    ticket.status = TicketStatus.IN_PROGRESS;
    ticket.updatedAt = Instant.parse("2026-01-01T00:00:00Z");
    when(tickets.findById(ticket.id)).thenReturn(Optional.of(ticket));
  }

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void assignedAgentResolvesWithTrimmedResolutionAndNotifiesOwner() {
    authenticate(agent);
    Instant before = Instant.now();

    var result =
        service.transition(
            ticket.id, new TransitionRequest(TicketStatus.RESOLVED, "  Reinstalled driver  "));

    assertThat(result.status()).isEqualTo(TicketStatus.RESOLVED);
    assertThat(result.resolution()).isEqualTo("Reinstalled driver");
    assertThat(result.resolvedAt()).isBetween(before, Instant.now());
    assertThat(result.updatedAt()).isBetween(before, Instant.now());
    assertThat(result.closedAt()).isNull();
    verify(statuses)
        .save(
            argThat(h ->
                h.ticket == ticket
                    && h.oldStatus == TicketStatus.IN_PROGRESS
                    && h.newStatus == TicketStatus.RESOLVED
                    && h.changedBy == agent));
    verify(notifications)
        .save(
            argThat(
                n -> n.user == employee && n.ticket == ticket && n.message.contains("RESOLVED")));
    verifyNoMoreInteractions(notifications);
  }

  @Test
  void resolutionWithoutExplanationIsRejectedWithoutSideEffects() {
    authenticate(agent);
    Instant updatedAt = ticket.updatedAt;

    assertThatThrownBy(() ->
            service.transition(ticket.id, new TransitionRequest(TicketStatus.RESOLVED, "   ")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Resolution is required");

    assertThat(ticket.status).isEqualTo(TicketStatus.IN_PROGRESS);
    assertThat(ticket.resolution).isNull();
    assertThat(ticket.resolvedAt).isNull();
    assertThat(ticket.updatedAt).isEqualTo(updatedAt);
    verifyNoInteractions(statuses, notifications);
  }

  @Test
  void agentCannotSkipAssignedTicketDirectlyToResolved() {
    authenticate(agent);
    ticket.status = TicketStatus.ASSIGNED;
    Instant updatedAt = ticket.updatedAt;

    assertThatThrownBy(() ->
            service.transition(ticket.id, new TransitionRequest(TicketStatus.RESOLVED, "Fixed")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Invalid status transition");

    assertThat(ticket.status).isEqualTo(TicketStatus.ASSIGNED);
    assertThat(ticket.resolution).isNull();
    assertThat(ticket.resolvedAt).isNull();
    assertThat(ticket.updatedAt).isEqualTo(updatedAt);
    verifyNoInteractions(statuses, notifications);
  }

  @Test
  void ownerReopensResolvedTicketToAssignedAndClearsResolution() {
    authenticate(employee);
    ticket.status = TicketStatus.RESOLVED;
    ticket.resolution = "Previous fix";
    ticket.resolvedAt = Instant.parse("2026-01-02T00:00:00Z");

    var result = service.transition(ticket.id, new TransitionRequest(TicketStatus.OPEN, null));

    assertThat(result.status()).isEqualTo(TicketStatus.ASSIGNED);
    assertThat(result.assignedAgent().id()).isEqualTo(agent.getId());
    assertThat(result.resolution()).isNull();
    assertThat(result.resolvedAt()).isNull();
    assertThat(result.closedAt()).isNull();
    verify(statuses)
        .save(
            argThat(h ->
                h.ticket == ticket
                    && h.oldStatus == TicketStatus.RESOLVED
                    && h.newStatus == TicketStatus.ASSIGNED
                    && h.changedBy == employee));
    verify(notifications)
        .save(
            argThat(n -> n.user == agent && n.ticket == ticket && n.message.contains("ASSIGNED")));
    verifyNoMoreInteractions(notifications);
  }

  @Test
  void ownerCannotCloseTicketBeforeAgentResolvesIt() {
    authenticate(employee);
    Instant updatedAt = ticket.updatedAt;

    assertThatThrownBy(
            () -> service.transition(ticket.id, new TransitionRequest(TicketStatus.CLOSED, null)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Employee may only close or reopen a resolved ticket");

    assertThat(ticket.status).isEqualTo(TicketStatus.IN_PROGRESS);
    assertThat(ticket.closedAt).isNull();
    assertThat(ticket.updatedAt).isEqualTo(updatedAt);
    verifyNoInteractions(statuses, notifications);
  }

  private void authenticate(User actor) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(actor.email, null));
    when(users.findByEmailIgnoreCase(actor.email)).thenReturn(Optional.of(actor));
  }

  private static User user(Long id, Role role) {
    User user =
        new User("User " + id, "EMP-" + id, "IT", "user" + id + "@example.com", "hash", role);
    user.setId(id);
    return user;
  }
}
