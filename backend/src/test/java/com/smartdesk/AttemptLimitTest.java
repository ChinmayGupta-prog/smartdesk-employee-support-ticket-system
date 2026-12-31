package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.exception.TooManyAttemptsException;
import com.smartdesk.repository.*;
import com.smartdesk.service.*;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AttemptLimitTest {
  private static class MutableClock extends Clock {
    Instant now = Instant.parse("2026-01-01T00:00:00Z");

    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    public Clock withZone(ZoneId z) {
      return this;
    }

    public Instant instant() {
      return now;
    }
  }

  private final MutableClock clock = new MutableClock();
  private final AttemptLimiter limiter = new AttemptLimiter(5, 15, clock);

  @Test
  void blocksAfterTooManyFailures() {
    for (int i = 0; i < 5; i++) {
      limiter.check("k");
      limiter.failure("k");
    }
    assertThatThrownBy(() -> limiter.check("k")).isInstanceOf(TooManyAttemptsException.class);
  }

  @Test
  void otherKeysAreNotAffected() {
    for (int i = 0; i < 5; i++) {
      limiter.failure("a");
    }
    assertThatCode(() -> limiter.check("b")).doesNotThrowAnyException();
  }

  @Test
  void allowsAgainAfterTheWindow() {
    for (int i = 0; i < 5; i++) {
      limiter.failure("k");
    }
    clock.now = clock.now.plus(Duration.ofMinutes(16));
    assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();
  }

  @Test
  void successClearsTheCounter() {
    for (int i = 0; i < 4; i++) {
      limiter.failure("k");
    }
    limiter.success("k");
    limiter.failure("k");
    assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();
  }

  // --- AuthService wiring ---
  private final UserRepository users = mock(UserRepository.class);
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
  private final AuthService auth =
      new AuthService(
          users,
          mock(RefreshTokenRepository.class),
          encoder,
          new JwtService("unit-test-secret-unit-test-secret-1234567890", 15),
          7,
          limiter);

  @Test
  void loginIsBlockedAfterRepeatedWrongPasswords() {
    when(users.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.empty());
    var r = new LoginRequest("a@example.com", "wrong");
    for (int i = 0; i < 5; i++) {
      assertThatThrownBy(() -> auth.login(r)).isInstanceOf(BadCredentialsException.class);
    }
    assertThatThrownBy(() -> auth.login(r)).isInstanceOf(TooManyAttemptsException.class);
  }

  @Test
  void activationGuessingIsBlocked() {
    when(users.findByEmployeeIdAndEmailIgnoreCase(any(), any())).thenReturn(Optional.empty());
    for (int i = 0; i < 5; i++) {
      var r =
          new ActivateRequest(
              "EMP-1", "a@example.com", String.format("%06d", i), "Strong@123", "Strong@123");
      assertThatThrownBy(() -> auth.activate(r)).isInstanceOf(BadCredentialsException.class);
    }
    var next = new ActivateRequest("EMP-1", "a@example.com", "999999", "Strong@123", "Strong@123");
    assertThatThrownBy(() -> auth.activate(next)).isInstanceOf(TooManyAttemptsException.class);
  }
}
