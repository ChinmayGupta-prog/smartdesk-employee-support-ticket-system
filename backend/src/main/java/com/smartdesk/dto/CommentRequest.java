package com.smartdesk.dto;

import jakarta.validation.constraints.*;

public record CommentRequest(@NotBlank @Size(max = 5000) String body) {}
