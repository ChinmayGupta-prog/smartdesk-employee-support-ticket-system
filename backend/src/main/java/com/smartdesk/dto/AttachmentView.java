package com.smartdesk.dto;

import java.time.Instant;

public record AttachmentView(
    Long id, String originalName, String contentType, long sizeBytes, Instant createdAt) {}
