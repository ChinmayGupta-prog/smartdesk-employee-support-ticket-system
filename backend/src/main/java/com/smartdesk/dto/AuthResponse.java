package com.smartdesk.dto;

import java.time.Instant;

public record AuthResponse(
    String accessToken, String refreshToken, Instant accessExpiresAt, UserView user) {}
