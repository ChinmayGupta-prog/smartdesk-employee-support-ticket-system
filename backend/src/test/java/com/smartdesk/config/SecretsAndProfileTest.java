package com.smartdesk.config;

import static org.assertj.core.api.Assertions.*;

import com.smartdesk.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

class SecretsAndProfileTest {
  @Test
  void demoAccountsOnlyExistInDevProfile() {
    Profile p = SeedData.class.getAnnotation(Profile.class);
    assertThat(p).isNotNull();
    assertThat(p.value()).containsExactly("dev");
  }

  @Test
  void missingSecretIsRejected() {
    assertThatThrownBy(() -> new JwtService("", 15))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("JWT_SECRET");
  }

  @Test
  void shortSecretIsRejected() {
    assertThatThrownBy(() -> new JwtService("too-short", 15))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("JWT_SECRET");
  }

  @Test
  void previouslyPublishedDefaultsAreRejected() {
    assertThatThrownBy(
            () -> new JwtService("change-me-in-production-change-me-in-production-123456", 15))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(
            () -> new JwtService("local-development-secret-change-before-production-123456789", 15))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void strongSecretIsAccepted() {
    assertThatCode(() -> new JwtService("k3v9Qz1xLw8Rt5Yp2Nc7Hd4Gs6Bm0Ja-unit-test", 15))
        .doesNotThrowAnyException();
  }
}
