package com.smartdesk.controller;

import com.smartdesk.dto.*;
import com.smartdesk.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
  private final AuthService auth;

  AuthController(AuthService a) {
    auth = a;
  }

  @PostMapping("/activate")
  ResponseEntity<AuthResponse> activate(@Valid @RequestBody ActivateRequest r) {
    return ResponseEntity.ok(auth.activate(r));
  }

  @PostMapping("/login")
  AuthResponse login(@Valid @RequestBody LoginRequest r) {
    return auth.login(r);
  }

  @PostMapping("/refresh")
  AuthResponse refresh(@Valid @RequestBody RefreshRequest r) {
    return auth.refresh(r.refreshToken());
  }

  @PostMapping("/logout")
  ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest r) {
    auth.logout(r.refreshToken());
    return ResponseEntity.noContent().build();
  }
}
