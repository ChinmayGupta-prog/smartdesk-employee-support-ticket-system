package com.smartdesk.dto;

import com.smartdesk.entity.AdministratorTransfer;
import java.time.Instant;

public record AdministratorTransferView(
    Long id,
    UserView previousAdministrator,
    UserView newAdministrator,
    String status,
    Instant transferredAt) {
  public static AdministratorTransferView of(AdministratorTransfer t) {
    return new AdministratorTransferView(
        t.id,
        UserView.of(t.previousAdministrator),
        UserView.of(t.newAdministrator),
        t.status.name(),
        t.transferredAt);
  }
}
