package com.smartdesk.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.smartdesk.entity.*;
import com.smartdesk.repository.NotificationRepository;
import com.smartdesk.service.TicketService;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;

class NotificationControllerTest {
  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final TicketService tickets = mock(TicketService.class);
  private final NotificationController controller =
      new NotificationController(notifications, tickets);
  private final User owner =
      new User("Owner", "QA-1", "IT", "owner@example.com", "hash", Role.EMPLOYEE);

  private Notification notification() {
    owner.setId(1L);
    when(tickets.current()).thenReturn(owner);
    // A lazy ticket proxy exposes the identifier through its getter, not its public field.
    Ticket ticket = mock(Ticket.class);
    when(ticket.getId()).thenReturn(42L);
    Notification n = new Notification(owner, ticket, "Ticket updated");
    n.id = 7L;
    return n;
  }

  @Test
  void pagedListPreservesLazyTicketId() {
    Notification n = notification();
    Pageable page = PageRequest.of(1, 20);
    when(notifications.findByUserId(1L, page)).thenReturn(new PageImpl<>(List.of(n), page, 21));
    var result = controller.list(page);
    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getContent().get(0).ticketId()).isEqualTo(42L);
  }

  @Test
  void markingReadPreservesLazyTicketId() {
    Notification n = notification();
    when(notifications.findById(7L)).thenReturn(Optional.of(n));
    var result = controller.read(7L);
    assertThat(result.ticketId()).isEqualTo(42L);
    assertThat(result.read()).isTrue();
  }

  @Test
  void notificationWithoutTicketRemainsValid() {
    Notification n = notification();
    n.ticket = null;
    when(notifications.findById(7L)).thenReturn(Optional.of(n));
    assertThat(controller.read(7L).ticketId()).isNull();
  }

  @Test
  void cannotMarkAnotherUsersNotificationRead() {
    Notification n = notification();
    User other = mock(User.class);
    when(other.getId()).thenReturn(2L);
    n.user = other;
    when(notifications.findById(7L)).thenReturn(Optional.of(n));
    assertThatThrownBy(() -> controller.read(7L)).isInstanceOf(EntityNotFoundException.class);
    assertThat(n.read).isFalse();
  }
}
