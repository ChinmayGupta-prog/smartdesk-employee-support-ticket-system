package com.smartdesk.config;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.smartdesk.controller.HealthController;
import com.smartdesk.repository.UserRepository;
import com.smartdesk.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = HealthController.class)
@Import({SecurityConfig.class, JwtFilter.class})
class HealthControllerTest {
  @Autowired MockMvc mvc;
  @MockitoBean UserRepository users;
  @MockitoBean JwtService jwt;

  @Test
  void answersWithoutLoginOrDatabase() throws Exception {
    mvc.perform(get("/api/v1/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ok"));
    verifyNoInteractions(users);
  }
}
