package com.smartdesk.dto;

import java.time.Instant;

public record NotificationView(
    Long id, Long ticketId, String message, boolean read, Instant createdAt) {}
