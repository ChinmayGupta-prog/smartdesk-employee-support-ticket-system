package com.smartdesk.dto;

import com.smartdesk.entity.Role;
import jakarta.validation.constraints.*;

public record ProvisionRequest(
    @NotBlank @Size(max = 120) String fullName,
    @NotBlank @Email @Size(max = 180) String email,
    @NotBlank @Size(max = 100) String department,
    @NotNull Role role) {}
