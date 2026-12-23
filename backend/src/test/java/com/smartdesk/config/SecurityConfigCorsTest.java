package com.smartdesk.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfigurationSource;
import java.lang.reflect.Method;
import java.util.Arrays;
import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigCorsTest {
  // Spring Security only picks up a CORS bean whose name is exactly "corsConfigurationSource".
  @Test void corsBeanHasTheNameSpringSecurityLooksFor() throws Exception{
    Method m=Arrays.stream(SecurityConfig.class.getDeclaredMethods())
      .filter(x->x.isAnnotationPresent(Bean.class)&&CorsConfigurationSource.class.isAssignableFrom(x.getReturnType()))
      .findFirst().orElseThrow();
    assertThat(m.getName()).isEqualTo("corsConfigurationSource");
  }

  @Test void devFrontendOriginIsAllowed() throws Exception{
    Method m=SecurityConfig.class.getDeclaredMethod("corsConfigurationSource",String.class);
    m.setAccessible(true);
    var source=(CorsConfigurationSource)m.invoke(new SecurityConfig(),"http://localhost:5173");
    var config=source.getCorsConfiguration(new MockHttpServletRequest("GET","/api/v1/auth/login"));
    assertThat(config.checkOrigin("http://localhost:5173")).isEqualTo("http://localhost:5173");
  }
}
