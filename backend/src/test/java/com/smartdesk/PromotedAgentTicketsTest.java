package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.smartdesk.dto.TransitionRequest;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.TicketService;
import jakarta.persistence.criteria.*;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * An employee who was promoted to support agent keeps access to the tickets they created, as the
 * employee.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
class PromotedAgentTicketsTest {
  private final TicketRepository tickets = mock(TicketRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final CommentRepository comments = mock(CommentRepository.class);
  private final TicketService service =
      new TicketService(
          tickets,
          users,
          mock(CategoryRepository.class),
          comments,
          mock(AssignmentHistoryRepository.class),
          mock(StatusHistoryRepository.class),
          mock(NotificationRepository.class),
          mock(AttachmentRepository.class));

  private final User employee = user(1L, Role.EMPLOYEE);
  private final User promoted =
      user(2L, Role.SUPPORT_AGENT); // created tickets while still an employee
  private final User otherAgent = user(3L, Role.SUPPORT_AGENT);
  private final User admin = user(9L, Role.ADMIN);

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  private static User user(Long id, Role role) {
    User u = new User("User " + id, "EMP-" + id, "IT", "user" + id + "@example.com", "hash", role);
    u.setId(id);
    return u;
  }

  private void authenticate(User actor) {
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(actor.getEmail(), null));
    when(users.findByEmailIgnoreCase(actor.getEmail())).thenReturn(Optional.of(actor));
  }

  private Ticket ticket(User creator, User assigned, TicketStatus status) {
    Ticket t = new Ticket("Printer", "Offline", Priority.MEDIUM, new Category("IT"), creator);
    t.id = 10L;
    t.ticketNumber = "SD-10";
    t.status = status;
    t.assignedAgent = assigned;
    when(tickets.findById(10L)).thenReturn(Optional.of(t));
    return t;
  }

  // --- list / dashboard counts ---
  @Test
  void agentListShowsAssignedOrCreatedTicketsAndKeepsTicketsWithoutAnAgent() {
    authenticate(promoted);
    when(tickets.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
    service.list(null, null, null, null, PageRequest.of(0, 20));
    var captor = ArgumentCaptor.forClass(Specification.class);
    verify(tickets).findAll(captor.capture(), any(Pageable.class));

    Root root = mock(Root.class);
    CriteriaBuilder cb = mock(CriteriaBuilder.class);
    Path path = mock(Path.class), idPath = mock(Path.class);
    Join join = mock(Join.class);
    when(cb.equal(any(Expression.class), any(Object.class))).thenReturn(mock(Predicate.class));
    when(root.get(anyString())).thenReturn(path);
    when(path.get(anyString())).thenReturn(idPath);
    when(root.join(anyString(), any(JoinType.class))).thenReturn(join);
    when(join.get(anyString())).thenReturn(idPath);
    captor.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

    // "assigned to me OR created by me", joined with a LEFT join so a ticket without an agent is
    // not dropped
    verify(cb).or(any(Expression.class), any(Expression.class));
    verify(root).join("assignedAgent", JoinType.LEFT);
    verify(root, never()).get("assignedAgent");
    verify(root).get("employee");
  }

  // --- opening, commenting ---
  @Test
  void promotedAgentCanOpenAndCommentOnTheirOwnTicketWithoutAnAgent() {
    authenticate(promoted);
    ticket(promoted, null, TicketStatus.OPEN);
    assertThatCode(() -> service.get(10L)).doesNotThrowAnyException();
    assertThatCode(() -> service.comment(10L, "Any update?")).doesNotThrowAnyException();
    verify(comments).save(any(Comment.class));
  }

  @Test
  void agentStillCannotSeeAnotherPersonsUnassignedTicket() {
    authenticate(promoted);
    ticket(employee, null, TicketStatus.OPEN);
    assertThatThrownBy(() -> service.get(10L)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void agentStillCannotSeeTicketAssignedToAnotherAgent() {
    authenticate(promoted);
    ticket(employee, otherAgent, TicketStatus.ASSIGNED);
    assertThatThrownBy(() -> service.get(10L)).isInstanceOf(AccessDeniedException.class);
  }

  // --- acting as the employee on their own tickets ---
  @Test
  void promotedAgentCanCloseTheirOwnResolvedTicket() {
    authenticate(promoted);
    Ticket t = ticket(promoted, otherAgent, TicketStatus.RESOLVED);
    service.transition(10L, new TransitionRequest(TicketStatus.CLOSED, null));
    assertThat(t.status).isEqualTo(TicketStatus.CLOSED);
  }

  @Test
  void promotedAgentCanReopenTheirOwnResolvedTicket() {
    authenticate(promoted);
    Ticket t = ticket(promoted, otherAgent, TicketStatus.RESOLVED);
    service.transition(10L, new TransitionRequest(TicketStatus.ASSIGNED, null));
    assertThat(t.status).isEqualTo(TicketStatus.ASSIGNED);
  }

  @Test
  void promotedAgentCannotDoAgentActionsOnTheirOwnTicketEvenIfItIsAssignedToThem() {
    authenticate(promoted);
    Ticket t = ticket(promoted, promoted, TicketStatus.ASSIGNED);
    assertThatThrownBy(
            () -> service.transition(10L, new TransitionRequest(TicketStatus.IN_PROGRESS, null)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Employee may only close or reopen a resolved ticket");
    assertThat(t.status).isEqualTo(TicketStatus.ASSIGNED);
  }

  @Test
  void agentStillWorksOnTicketsAssignedToThemThatTheyDidNotCreate() {
    authenticate(promoted);
    Ticket t = ticket(employee, promoted, TicketStatus.ASSIGNED);
    service.transition(10L, new TransitionRequest(TicketStatus.IN_PROGRESS, null));
    assertThat(t.status).isEqualTo(TicketStatus.IN_PROGRESS);
  }

  // --- assigning ---
  @Test
  void adminCannotAssignATicketToItsCreator() {
    authenticate(admin);
    Ticket t = ticket(promoted, null, TicketStatus.OPEN);
    when(users.findById(2L)).thenReturn(Optional.of(promoted));
    assertThatThrownBy(() -> service.assign(10L, 2L))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("A ticket cannot be assigned to the person who created it");
    assertThat(t.assignedAgent).isNull();
    assertThat(t.status).isEqualTo(TicketStatus.OPEN);
  }

  @Test
  void adminCanReassignATicketThatIsAlreadyAssignedToItsCreator() {
    authenticate(admin);
    Ticket t = ticket(promoted, promoted, TicketStatus.ASSIGNED);
    when(users.findById(3L)).thenReturn(Optional.of(otherAgent));
    service.assign(10L, 3L);
    assertThat(t.assignedAgent).isSameAs(otherAgent);
  }
}
