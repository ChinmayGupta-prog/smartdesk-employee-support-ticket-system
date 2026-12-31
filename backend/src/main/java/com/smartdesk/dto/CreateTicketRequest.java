package com.smartdesk.dto;

import com.smartdesk.entity.Priority;
import jakarta.validation.constraints.*;

public record CreateTicketRequest(
    @NotBlank @Size(max = 160) String title,
    @NotBlank @Size(max = 5000) String description,
    @NotNull Priority priority,
    @NotNull Long categoryId) {}
