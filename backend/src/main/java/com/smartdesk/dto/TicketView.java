package com.smartdesk.dto;

import com.smartdesk.entity.*;
import java.time.Instant;
import java.util.List;

public record TicketView(
    Long id,
    String ticketNumber,
    String title,
    String description,
    Priority priority,
    TicketStatus status,
    Long categoryId,
    String category,
    UserView employee,
    UserView assignedAgent,
    String resolution,
    Instant createdAt,
    Instant updatedAt,
    Instant resolvedAt,
    Instant closedAt,
    List<CommentView> comments,
    List<AttachmentView> attachments,
    List<HistoryView> history) {}
