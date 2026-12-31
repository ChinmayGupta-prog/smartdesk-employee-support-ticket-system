package com.smartdesk.dto;

import jakarta.validation.constraints.*;

public record ActivateRequest(
    @NotBlank String employeeId,
    @NotBlank @Email String email,
    @NotBlank String activationCode,
    @NotBlank
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
            message =
                "must be at least 8 characters with an uppercase letter, a lowercase letter, a"
                    + " number and a special character")
        String password,
    @NotBlank String confirmPassword) {}
