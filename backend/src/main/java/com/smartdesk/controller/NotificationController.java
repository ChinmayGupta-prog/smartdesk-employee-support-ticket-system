package com.smartdesk.controller;

import com.smartdesk.dto.NotificationView;
import com.smartdesk.entity.*;
import com.smartdesk.repository.NotificationRepository;
import com.smartdesk.service.TicketService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
class NotificationController {
  private final NotificationRepository notifications;
  private final TicketService tickets;

  NotificationController(NotificationRepository n, TicketService t) {
    notifications = n;
    tickets = t;
  }

  @GetMapping
  Page<NotificationView> list(
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable p) {
    User u = tickets.current();
    return notifications
        .findByUserId(u.getId(), p)
        .map(n ->
            new NotificationView(
                n.id, n.ticket == null ? null : n.ticket.getId(), n.message, n.read, n.createdAt));
  }

  @GetMapping("/unread-count")
  long count() {
    return notifications.countByUserIdAndReadFalse(tickets.current().getId());
  }

  @PatchMapping("/{id}/read")
  @Transactional
  NotificationView read(@PathVariable Long id) {
    User u = tickets.current();
    Notification n =
        notifications
            .findById(id)
            .filter(x -> x.user.getId().equals(u.getId()))
            .orElseThrow(() -> new EntityNotFoundException("Notification not found"));
    n.read = true;
    return new NotificationView(
        n.id, n.ticket == null ? null : n.ticket.getId(), n.message, true, n.createdAt);
  }
}
