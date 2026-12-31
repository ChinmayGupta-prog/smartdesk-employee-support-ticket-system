package com.smartdesk.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigCorsTest {
  // Spring Security only picks up a CORS bean whose name is exactly "corsConfigurationSource".
  @Test
  void corsBeanHasTheNameSpringSecurityLooksFor() throws Exception {
    Method m =
        Arrays.stream(SecurityConfig.class.getDeclaredMethods())
            .filter(x ->
                x.isAnnotationPresent(Bean.class)
                    && CorsConfigurationSource.class.isAssignableFrom(x.getReturnType()))
            .findFirst()
            .orElseThrow();
    assertThat(m.getName()).isEqualTo("corsConfigurationSource");
  }

  // Reads the real settings files, the same way Spring does for the given profile.
  private CorsConfiguration cors(String frontend, String... profiles) {
    var context = new AtomicReference<CorsConfiguration>();
    new ApplicationContextRunner()
        .withInitializer(new ConfigDataApplicationContextInitializer())
        .withPropertyValues(
            "spring.profiles.active=" + String.join(",", profiles), "FRONTEND_ORIGIN=" + frontend)
        .withBean(CorsSettings.class)
        .run(c -> {
          assertThat(c).hasNotFailed();
          var s = c.getBean(CorsSettings.class);
          context.set(
              new SecurityConfig()
                  .corsConfigurationSource(s.origin, s.localOrigins)
                  .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/auth/login")));
        });
    return context.get();
  }

  static class CorsSettings {
    @Value("${app.frontend-origin}")
    String origin;

    @Value("${app.local-origins}")
    List<String> localOrigins;
  }

  @Test
  void devProfileAllowsAnyLocalPort() {
    var config = cors("http://localhost:5173", "dev");
    assertThat(config.checkOrigin("http://localhost:5173")).isNotNull();
    assertThat(config.checkOrigin("http://localhost:5174")).isNotNull();
    assertThat(config.checkOrigin("http://127.0.0.1:5173")).isNotNull();
    assertThat(config.checkOrigin("https://other.example")).isNull();
  }

  @Test
  void realServerAllowsOnlyItsOwnWebsite() {
    var config = cors("https://smartdesk.example");
    assertThat(config.checkOrigin("https://smartdesk.example")).isNotNull();
    assertThat(config.checkOrigin("http://localhost:5173")).isNull();
    assertThat(config.checkOrigin("http://127.0.0.1:5173")).isNull();
    assertThat(config.checkOrigin("https://other.example")).isNull();
  }
}
