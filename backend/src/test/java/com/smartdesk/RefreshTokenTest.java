package com.smartdesk;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.*;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class RefreshTokenTest {
  private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
  private final AuthService auth =
      new AuthService(
          mock(UserRepository.class),
          tokens,
          new BCryptPasswordEncoder(4),
          new JwtService("unit-test-secret-unit-test-secret-1234567890", 15),
          7,
          new AttemptLimiter(5, 15, Clock.systemUTC()));
  private final User user =
      new User("Asha", "EMP-1", "IT", "asha@example.com", "hash", Role.EMPLOYEE);
  private final RefreshToken old = new RefreshToken(user, "hash", Instant.now().plusSeconds(60));

  @BeforeEach
  void setUp() {
    user.setId(1L);
    old.id = 9L;
    when(tokens.findByTokenHashAndRevokedFalse(any())).thenReturn(Optional.of(old));
  }

  @Test
  void firstUseGetsANewToken() {
    when(tokens.useOnce(9L)).thenReturn(1);
    assertThat(auth.refresh("raw").refreshToken()).isNotBlank().isNotEqualTo("raw");
  }

  // Two requests can both read the token as unused. Only the one that marks it as used may
  // continue.
  @Test
  void requestThatLosesTheRaceIsRejected() {
    when(tokens.useOnce(9L)).thenReturn(0);
    assertThatThrownBy(() -> auth.refresh("raw")).isInstanceOf(BadCredentialsException.class);
    verify(tokens, never()).save(any());
  }
}
