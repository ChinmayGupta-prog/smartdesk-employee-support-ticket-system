package com.smartdesk.dto;

import com.smartdesk.entity.TicketStatus;
import jakarta.validation.constraints.*;

public record TransitionRequest(
    @NotNull TicketStatus status, @Size(max = 5000) String resolution) {}
