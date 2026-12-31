package com.smartdesk.dto;

import java.time.Instant;

public record ProvisionResponse(
    UserView user, String activationCode, Instant activationCodeExpiresAt) {}
