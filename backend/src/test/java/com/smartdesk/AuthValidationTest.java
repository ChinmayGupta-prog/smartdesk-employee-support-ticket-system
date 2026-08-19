package com.smartdesk;

import com.smartdesk.dto.ActivateRequest;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class AuthValidationTest {
  private final jakarta.validation.Validator validator=Validation.buildDefaultValidatorFactory().getValidator();
  @Test void strongActivationIsValid(){
    var request=new ActivateRequest("EMP-2026-0001","asha@example.com","123456","Strong@123","Strong@123");
    assertThat(validator.validate(request)).isEmpty();
  }
  @Test void weakPasswordIsRejected(){
    var request=new ActivateRequest("EMP-2026-0001","asha@example.com","123456","password","password");
    assertThat(validator.validate(request)).anyMatch(v->v.getPropertyPath().toString().equals("password"));
  }
  @Test void invalidEmailIsRejected(){
    var request=new ActivateRequest("EMP-2026-0001","not-email","123456","Strong@123","Strong@123");
    assertThat(validator.validate(request)).anyMatch(v->v.getPropertyPath().toString().equals("email"));
  }
}
