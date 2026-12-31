package com.smartdesk.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.smartdesk.repository.UserRepository;
import com.smartdesk.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ErrorPageSecurityTest.Dummy.class)
@Import({SecurityConfig.class, JwtFilter.class, ErrorPageSecurityTest.Dummy.class})
@TestPropertySource(properties = "app.frontend-origin=http://localhost:5173")
class ErrorPageSecurityTest {
  @org.springframework.web.bind.annotation.RestController
  static class Dummy {
    @org.springframework.web.bind.annotation.GetMapping("/dummy")
    String ok() {
      return "ok";
    }
  }

  @Autowired MockMvc mvc;
  @MockitoBean UserRepository users;
  @MockitoBean JwtService jwt;

  // Spring forwards failed requests to /error to build the reply. That page must not demand a
  // login,
  // otherwise every error (400, 404, 413, 500) is turned into a 401.
  @Test
  void errorPageDoesNotRequireLogin() throws Exception {
    assertThat(mvc.perform(get("/error")).andReturn().getResponse().getStatus()).isNotEqualTo(401);
  }

  @Test
  void otherApiPathsStillRequireLogin() throws Exception {
    assertThat(mvc.perform(get("/api/v1/tickets")).andReturn().getResponse().getStatus())
        .isEqualTo(401);
  }
}
