package com.smartdesk.dto;

import com.smartdesk.entity.Role;
import jakarta.validation.constraints.*;

public record AdminUserRequest(
    @NotBlank @Size(max = 120) String fullName,
    @NotBlank @Size(max = 40) String employeeId,
    @Size(max = 100) String department,
    @NotBlank @Email @Size(max = 180) String email,
    @NotBlank
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
            message =
                "must be at least 8 characters with an uppercase letter, a lowercase letter, a"
                    + " number and a special character")
        String password,
    @NotNull Role role) {}
