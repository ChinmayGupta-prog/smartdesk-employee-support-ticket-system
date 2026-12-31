package com.smartdesk.dto;

import com.smartdesk.entity.TicketStatus;
import java.time.Instant;

public record HistoryView(
    TicketStatus from, TicketStatus to, String changedBy, Instant changedAt) {}
