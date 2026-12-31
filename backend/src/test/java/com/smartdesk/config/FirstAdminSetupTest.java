package com.smartdesk.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.smartdesk.entity.*;
import com.smartdesk.repository.UserRepository;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class FirstAdminSetupTest {
  private final UserRepository users = mock(UserRepository.class);
  private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

  private void run(String email, String password) {
    new FirstAdminSetup(
            users,
            encoder,
            Validation.buildDefaultValidatorFactory().getValidator(),
            "Owner",
            email,
            password)
        .run();
  }

  @Test
  void createsAnActiveAdministratorWithAHashedPassword() {
    run("owner@example.com", "Private#Pass9");
    ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
    verify(users).save(saved.capture());
    User u = saved.getValue();
    assertThat(u.getRole()).isEqualTo(Role.ADMIN);
    assertThat(u.isActive()).isTrue();
    assertThat(u.getAdministratorState()).isEqualTo(AdministratorState.ACTIVE);
    assertThat(encoder.matches("Private#Pass9", u.getPasswordHash())).isTrue();
  }

  @Test
  void changesNothingWhenAnAdministratorExists() {
    when(users.existsByRole(Role.ADMIN)).thenReturn(true);
    run("other@example.com", "Private#Pass9");
    verify(users, never()).save(any());
  }

  @Test
  void doesNothingWithoutSettings() {
    run("", "");
    verify(users, never()).save(any());
  }

  @Test
  void weakPasswordStopsStartupWithoutPrintingIt() {
    assertThatThrownBy(() -> run("owner@example.com", "weakpass"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("password must be at least 8 characters")
        .hasMessageNotContaining("weakpass");
    verify(users, never()).save(any());
  }

  @Test
  void publicDemoPasswordIsRefused() {
    assertThatThrownBy(() -> run("owner@example.com", "SmartDesk@123"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("demo password");
  }

  @Test
  void isNotUsedInTheDevProfile() {
    assertThat(FirstAdminSetup.class.getAnnotation(Profile.class).value()).containsExactly("!dev");
  }
}
