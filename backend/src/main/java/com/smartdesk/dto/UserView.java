package com.smartdesk.dto;

import com.smartdesk.entity.*;

public record UserView(
    Long id,
    String fullName,
    String employeeId,
    String department,
    String email,
    Role role,
    boolean active,
    AdministratorState administratorState,
    AccountState accountState) {
  public static UserView of(User u) {
    return new UserView(
        u.getId(),
        u.getFullName(),
        u.getEmployeeId(),
        u.getDepartment(),
        u.getEmail(),
        u.getRole(),
        u.isActive(),
        u.getAdministratorState(),
        u.getAccountState());
  }
}
