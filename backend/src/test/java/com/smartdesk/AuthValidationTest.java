package com.smartdesk;

import static org.assertj.core.api.Assertions.assertThat;

import com.smartdesk.dto.ActivateRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class AuthValidationTest {
  private final jakarta.validation.Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void strongActivationIsValid() {
    var request =
        new ActivateRequest(
            "EMP-2026-0001", "asha@example.com", "123456", "Strong@123", "Strong@123");
    assertThat(validator.validate(request)).isEmpty();
  }

  @Test
  void weakPasswordIsRejected() {
    var request =
        new ActivateRequest("EMP-2026-0001", "asha@example.com", "123456", "password", "password");
    assertThat(validator.validate(request))
        .anyMatch(v -> v.getPropertyPath().toString().equals("password"));
  }

  @Test
  void messagesAreReadable() {
    var password =
        new ActivateRequest("EMP-2026-0001", "asha@example.com", "123456", "password", "password");
    assertThat(validator.validate(password))
        .extracting(v -> v.getMessage())
        .containsExactly(
            "must be at least 8 characters with an uppercase letter, a lowercase letter, a number"
                + " and a special character");
    var ticket =
        new com.smartdesk.dto.CreateTicketRequest(
            "x".repeat(161), " ", com.smartdesk.entity.Priority.LOW, null);
    assertThat(validator.validate(ticket))
        .extracting(v -> v.getPropertyPath() + ": " + v.getMessage())
        .containsExactlyInAnyOrder(
            "title: must be 160 characters or less",
            "description: must be filled in",
            "categoryId: must be filled in");
  }

  @Test
  void invalidEmailIsRejected() {
    var request =
        new ActivateRequest("EMP-2026-0001", "not-email", "123456", "Strong@123", "Strong@123");
    assertThat(validator.validate(request))
        .anyMatch(v -> v.getPropertyPath().toString().equals("email"));
  }
}
