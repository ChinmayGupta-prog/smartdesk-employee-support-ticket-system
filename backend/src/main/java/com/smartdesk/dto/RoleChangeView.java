package com.smartdesk.dto;

import com.smartdesk.entity.*;
import java.time.Instant;

public record RoleChangeView(
    Long id, Role oldRole, Role newRole, String changedBy, Instant changedAt) {
  public static RoleChangeView of(RoleChangeHistory h) {
    return new RoleChangeView(h.id, h.oldRole, h.newRole, h.changedBy.getFullName(), h.changedAt);
  }
}
