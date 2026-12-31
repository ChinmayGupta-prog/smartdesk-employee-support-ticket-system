package com.smartdesk.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

class ApiExceptionHandlerTest {
  @RestController
  static class Probe {
    @PostMapping("/probe/json")
    String json(@RequestBody Map<String, String> body) {
      return "ok";
    }

    @GetMapping("/probe/number")
    String number(@RequestParam int n) {
      return "ok";
    }

    @GetMapping("/probe/missing")
    String missing() throws Exception {
      throw new NoResourceFoundException(HttpMethod.GET, "/probe/missing");
    }

    @GetMapping("/probe/upload")
    String upload() {
      throw new MaxUploadSizeExceededException(DataSize.ofMegabytes(10).toBytes());
    }

    @GetMapping("/probe/sql")
    String sql() {
      throw new org.springframework.dao.DataIntegrityViolationException(
          "insert into users secret_column");
    }

    @GetMapping("/probe/stale")
    String stale() {
      throw new org.springframework.orm.ObjectOptimisticLockingFailureException("Ticket", 1L);
    }

    @GetMapping("/probe/sort")
    String sort() {
      throw new org.springframework.data.mapping.PropertyReferenceException(
          "nope",
          org.springframework.data.util.TypeInformation.of(String.class),
          java.util.List.of());
    }

    @GetMapping("/probe/boom")
    String boom() {
      throw new IllegalStateException("secret internal detail");
    }
  }

  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new Probe())
          .setControllerAdvice(new ApiExceptionHandler())
          .build();

  @Test
  void badJsonIs400WithClearMessage() throws Exception {
    mvc.perform(post("/probe/json").contentType(MediaType.APPLICATION_JSON).content("{not json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("The request body is missing or is not valid JSON"));
  }

  @Test
  void wrongParameterTypeIs400() throws Exception {
    mvc.perform(get("/probe/number").param("n", "abc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Invalid value for parameter 'n'"));
  }

  @Test
  void unknownUrlIs404() throws Exception {
    mvc.perform(get("/probe/missing"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("The requested resource was not found"));
  }

  @Test
  void tooLargeUploadIs413() throws Exception {
    mvc.perform(get("/probe/upload"))
        .andExpect(status().isPayloadTooLarge())
        .andExpect(jsonPath("$.message").value("The file is too large. The maximum size is 10 MB"));
  }

  @Test
  void wrongMethodKeepsItsOwnStatus() throws Exception {
    mvc.perform(get("/probe/json")).andExpect(status().isMethodNotAllowed());
  }

  @Test
  void databaseErrorDoesNotShowSql() throws Exception {
    mvc.perform(get("/probe/sql"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.message")
                .value("This could not be saved. A value may already be in use or be too long"));
  }

  @Test
  void simultaneousChangeIs409() throws Exception {
    mvc.perform(get("/probe/stale"))
        .andExpect(status().isConflict())
        .andExpect(
            jsonPath("$.message")
                .value("This was just changed by someone else. Refresh and try again"));
  }

  @Test
  void unknownSortFieldIs400() throws Exception {
    mvc.perform(get("/probe/sort"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Cannot sort by 'nope'"));
  }

  @Test
  void unexpectedErrorIs500WithoutLeakingDetails() throws Exception {
    mvc.perform(get("/probe/boom"))
        .andExpect(status().isInternalServerError())
        .andExpect(
            jsonPath("$.message").value("Something went wrong on our side. Please try again later"))
        .andExpect(
            content()
                .string(
                    org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret internal detail"))));
  }
}
