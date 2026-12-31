package com.smartdesk.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

/**
 * Answers without login or database, so the website can wake a sleeping server and see when it is
 * ready.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {
  @GetMapping
  Map<String, String> health() {
    return Map.of("status", "ok");
  }
}
