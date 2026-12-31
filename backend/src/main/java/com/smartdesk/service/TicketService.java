package com.smartdesk.service;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {
  private final TicketRepository tickets;
  private final UserRepository users;
  private final CategoryRepository categories;
  private final CommentRepository comments;
  private final AssignmentHistoryRepository assignments;
  private final StatusHistoryRepository statuses;
  private final NotificationRepository notifications;
  private final AttachmentRepository attachments;

  public TicketService(
      TicketRepository t,
      UserRepository u,
      CategoryRepository c,
      CommentRepository cm,
      AssignmentHistoryRepository a,
      StatusHistoryRepository s,
      NotificationRepository n,
      AttachmentRepository at) {
    tickets = t;
    users = u;
    categories = c;
    comments = cm;
    assignments = a;
    statuses = s;
    notifications = n;
    attachments = at;
  }

  public User current() {
    return users
        .findByEmailIgnoreCase(SecurityContextHolder.getContext().getAuthentication().getName())
        .orElseThrow();
  }

  @Transactional
  public TicketView create(CreateTicketRequest r) {
    User employee = current();
    if (employee.role != Role.EMPLOYEE) {
      throw new AccessDeniedException("Only employees can create tickets");
    }
    Category c =
        categories
            .findById(r.categoryId())
            .filter(x -> x.active)
            .orElseThrow(() -> new EntityNotFoundException("Category not found"));
    Ticket t =
        tickets.save(
            new Ticket(r.title().trim(), r.description().trim(), r.priority(), c, employee));
    t.ticketNumber =
        "SD-"
            + Instant.now().atZone(java.time.ZoneOffset.UTC).getYear()
            + "-"
            + String.format("%06d", t.id);
    statuses.save(new StatusHistory(t, null, TicketStatus.OPEN, employee));
    if (employee.role == Role.EMPLOYEE) {
      notifications.save(
          new Notification(employee, t, "Ticket " + t.ticketNumber + " was created"));
    }
    return view(t, true);
  }

  @Transactional(readOnly = true)
  public Page<TicketView> list(
      TicketStatus status, Priority priority, Long categoryId, String query, Pageable page) {
    User u = current();
    return tickets
        .findAll(
            (root, cq, cb) -> {
              List<jakarta.persistence.criteria.Predicate> p = new ArrayList<>();
              if (u.role == Role.EMPLOYEE) {
                p.add(cb.equal(root.get("employee").get("id"), u.getId()));
              }
              // Assigned to me OR created by me. LEFT join keeps tickets that have no agent yet (a
              // plain path would drop them).
              if (u.getRole() == Role.SUPPORT_AGENT) {
                p.add(
                    cb.or(
                        cb.equal(
                            root.join("assignedAgent", jakarta.persistence.criteria.JoinType.LEFT)
                                .get("id"),
                            u.getId()),
                        cb.equal(root.get("employee").get("id"), u.getId())));
              }
              if (status != null) {
                p.add(cb.equal(root.get("status"), status));
              }
              if (priority != null) {
                p.add(cb.equal(root.get("priority"), priority));
              }
              if (categoryId != null) {
                p.add(cb.equal(root.get("category").get("id"), categoryId));
              }
              if (query != null && !query.isBlank()) {
                // % and _ are wildcards in SQL LIKE, so escape them to search for the characters
                // themselves.
                String q =
                    "%"
                        + query
                            .trim()
                            .toLowerCase()
                            .replace("\\", "\\\\")
                            .replace("%", "\\%")
                            .replace("_", "\\_")
                        + "%";
                p.add(
                    cb.or(
                        cb.like(cb.lower(root.get("title")), q, '\\'),
                        cb.like(cb.lower(root.get("ticketNumber")), q, '\\')));
              }
              return cb.and(p.toArray(jakarta.persistence.criteria.Predicate[]::new));
            },
            page)
        .map(t -> view(t, false));
  }

  @Transactional(readOnly = true)
  public Map<TicketStatus, Long> stats() {
    Map<TicketStatus, Long> result = new EnumMap<>(TicketStatus.class);
    for (TicketStatus status : TicketStatus.values()) {
      result.put(status, list(status, null, null, null, PageRequest.of(0, 1)).getTotalElements());
    }
    return result;
  }

  @Transactional(readOnly = true)
  public TicketView get(Long id) {
    Ticket t = find(id);
    authorize(t);
    return view(t, true);
  }

  @Transactional
  public TicketView assign(Long id, Long agentId) {
    User admin = current();
    if (admin.role != Role.ADMIN) {
      throw new AccessDeniedException("Administrator required");
    }
    Ticket t = find(id);
    if (t.status == TicketStatus.RESOLVED || t.status == TicketStatus.CLOSED) {
      throw new IllegalArgumentException("Resolved or closed tickets cannot be assigned");
    }
    User agent =
        users
            .findById(agentId)
            .filter(u -> u.getRole() == Role.SUPPORT_AGENT && u.isActive())
            .orElseThrow(() -> new IllegalArgumentException("Active support agent not found"));
    if (agent.getId().equals(t.getEmployee().getId())) {
      throw new IllegalArgumentException(
          "A ticket cannot be assigned to the person who created it");
    }
    TicketStatus old = t.status;
    t.assignedAgent = agent;
    t.status = TicketStatus.ASSIGNED;
    t.updatedAt = Instant.now();
    assignments.save(new AssignmentHistory(t, agent, admin));
    statuses.save(new StatusHistory(t, old, t.status, admin));
    notifications.save(
        new Notification(agent, t, "Ticket " + t.ticketNumber + " was assigned to you"));
    notifications.save(
        new Notification(t.employee, t, "Ticket " + t.ticketNumber + " was assigned"));
    return view(t, true);
  }

  @Transactional
  public TicketView transition(Long id, TransitionRequest r) {
    User actor = current();
    Ticket t = find(id);
    authorize(t);
    TicketStatus old = t.status;
    if (actor.role == Role.ADMIN) {
      throw new AccessDeniedException(
          "Administrators assign tickets but do not change workflow status");
    }
    TicketStatus target = r.status();
    // The person who created the ticket always acts as the employee on it, even after being
    // promoted to agent.
    boolean creator = t.getEmployee().getId().equals(actor.getId());
    if (actor.getRole() == Role.EMPLOYEE || (actor.getRole() == Role.SUPPORT_AGENT && creator)) {
      boolean close = target == TicketStatus.CLOSED && old == TicketStatus.RESOLVED;
      boolean reopen =
          (target == TicketStatus.ASSIGNED || target == TicketStatus.OPEN)
              && old == TicketStatus.RESOLVED;
      if (!close && !reopen) {
        throw new IllegalArgumentException("Employee may only close or reopen a resolved ticket");
      }
      if (reopen) {
        if (t.assignedAgent == null) {
          throw new IllegalArgumentException("Resolved ticket has no assigned support agent");
        }
        target = TicketStatus.ASSIGNED;
      }
    } else if (actor.getRole() == Role.SUPPORT_AGENT) {
      Set<TicketStatus> allowed =
          switch (old) {
            case ASSIGNED -> Set.of(TicketStatus.IN_PROGRESS);
            // Compatibility for tickets reopened by older versions as OPEN while
            // retaining their assigned agent.
            case OPEN -> Set.of(TicketStatus.IN_PROGRESS);
            case IN_PROGRESS -> Set.of(TicketStatus.WAITING_FOR_EMPLOYEE, TicketStatus.RESOLVED);
            case WAITING_FOR_EMPLOYEE -> Set.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
            default -> Set.of();
          };
      if (!allowed.contains(target)) {
        throw new IllegalArgumentException("Invalid status transition");
      }
      if (target == TicketStatus.RESOLVED && (r.resolution() == null || r.resolution().isBlank())) {
        throw new IllegalArgumentException("Resolution is required");
      }
    }
    t.status = target;
    t.updatedAt = Instant.now();
    if (target == TicketStatus.RESOLVED) {
      t.resolution = r.resolution().trim();
      t.resolvedAt = Instant.now();
    }
    if (target == TicketStatus.CLOSED) {
      t.closedAt = Instant.now();
    }
    if (old == TicketStatus.RESOLVED && target == TicketStatus.ASSIGNED) {
      t.resolution = null;
      t.resolvedAt = null;
      t.closedAt = null;
    }
    statuses.save(new StatusHistory(t, old, t.status, actor));
    notifyOther(t, actor, "Ticket " + t.ticketNumber + " changed to " + t.status);
    return view(t, true);
  }

  @Transactional
  public TicketView comment(Long id, String body) {
    User actor = current();
    Ticket t = find(id);
    authorize(t);
    if (t.status == TicketStatus.CLOSED) {
      throw new IllegalArgumentException("Closed tickets are read-only");
    }
    comments.save(new Comment(t, actor, body.trim()));
    t.updatedAt = Instant.now();
    notifyOther(t, actor, "New comment on " + t.ticketNumber);
    return view(t, true);
  }

  public void authorize(Ticket t) {
    User u = current();
    if (u.getRole() == Role.EMPLOYEE && !t.getEmployee().getId().equals(u.getId())) {
      throw new AccessDeniedException("Access denied");
    }
    if (u.getRole() == Role.SUPPORT_AGENT) {
      boolean assignedToMe =
          t.getAssignedAgent() != null && t.getAssignedAgent().getId().equals(u.getId());
      boolean createdByMe = t.getEmployee().getId().equals(u.getId());
      if (!assignedToMe && !createdByMe) {
        throw new AccessDeniedException("Access denied");
      }
    }
  }

  private void notifyOther(Ticket t, User actor, String msg) {
    if (!t.employee.getId().equals(actor.getId())) {
      notifications.save(new Notification(t.employee, t, msg));
    }
    if (t.assignedAgent != null && !t.assignedAgent.getId().equals(actor.getId())) {
      notifications.save(new Notification(t.assignedAgent, t, msg));
    }
  }

  private Ticket find(Long id) {
    return tickets.findById(id).orElseThrow(() -> new EntityNotFoundException("Ticket not found"));
  }

  TicketView view(Ticket t, boolean details) {
    List<CommentView> cv =
        details
            ? comments.findByTicketIdOrderByCreatedAt(t.id).stream().map(CommentView::of).toList()
            : List.of();
    List<AttachmentView> av =
        details
            ? attachments.findByTicketId(t.id).stream()
                .map(a ->
                    new AttachmentView(
                        a.id, a.originalName, a.contentType, a.sizeBytes, a.createdAt))
                .toList()
            : List.of();
    List<HistoryView> hv =
        details
            ? statuses.findByTicketIdOrderByChangedAt(t.id).stream()
                .map(h ->
                    new HistoryView(
                        h.oldStatus, h.newStatus, h.changedBy.getFullName(), h.changedAt))
                .toList()
            : List.of();
    return new TicketView(
        t.id,
        t.ticketNumber,
        t.title,
        t.description,
        t.priority,
        t.status,
        t.category.getId(),
        t.category.getName(),
        UserView.of(t.employee),
        t.assignedAgent == null ? null : UserView.of(t.assignedAgent),
        t.resolution,
        t.createdAt,
        t.updatedAt,
        t.resolvedAt,
        t.closedAt,
        cv,
        av,
        hv);
  }
}
