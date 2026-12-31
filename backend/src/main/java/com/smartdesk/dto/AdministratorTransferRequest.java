package com.smartdesk.dto;

import jakarta.validation.constraints.NotNull;

public record AdministratorTransferRequest(@NotNull Long successorAdministratorId) {}
