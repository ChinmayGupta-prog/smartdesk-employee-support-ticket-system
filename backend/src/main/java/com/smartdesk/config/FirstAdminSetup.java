package com.smartdesk.config;

import com.smartdesk.dto.AdminUserRequest;
import com.smartdesk.entity.*;
import com.smartdesk.repository.UserRepository;
import jakarta.validation.Validator;
import java.util.stream.Collectors;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * A new server has no users, and only an administrator can create users. So the first administrator
 * comes from ADMIN_EMAIL and ADMIN_PASSWORD. Once any administrator exists these values are ignored
 * and change nothing.
 */
@Component
@Profile("!dev")
class FirstAdminSetup implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(FirstAdminSetup.class);
  private static final String DEMO_PASSWORD = "SmartDesk@123";
  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final Validator validator;
  private final String name;
  private final String email;
  private final String password;

  FirstAdminSetup(
      UserRepository users,
      PasswordEncoder encoder,
      Validator validator,
      @Value("${app.first-admin.name}") String name,
      @Value("${app.first-admin.email}") String email,
      @Value("${app.first-admin.password}") String password) {
    this.users = users;
    this.encoder = encoder;
    this.validator = validator;
    this.name = name.trim();
    this.email = email.trim();
    this.password = password;
  }

  @Override
  public void run(String... args) {
    if (users.existsByRole(Role.ADMIN)) {
      if (!password.isEmpty()) {
        log.info(
            "An administrator already exists, so ADMIN_PASSWORD is not used. You can remove it");
      }
      return;
    }
    if (email.isEmpty() && password.isEmpty()) {
      log.warn(
          "There is no administrator yet. Set ADMIN_EMAIL and ADMIN_PASSWORD and restart to create"
              + " the first one");
      return;
    }
    // Same rules as an administrator created in the app. The message names the field but never
    // prints the password.
    String problems =
        validator
            .validate(new AdminUserRequest(name, "ADM-001", null, email, password, Role.ADMIN))
            .stream()
            .map(v -> v.getPropertyPath() + " " + v.getMessage())
            .sorted()
            .collect(Collectors.joining("; "));
    if (!problems.isEmpty()) {
      throw new IllegalStateException(
          "Cannot create the first administrator. Check ADMIN_NAME, ADMIN_EMAIL and ADMIN_PASSWORD:"
              + " "
              + problems);
    }
    if (password.equals(DEMO_PASSWORD)) {
      throw new IllegalStateException(
          "ADMIN_PASSWORD is the public demo password. Choose a private one");
    }
    users.save(new User(name, "ADM-001", null, email, encoder.encode(password), Role.ADMIN));
    log.info(
        "The first administrator was created. Sign in, then remove ADMIN_PASSWORD from the server"
            + " settings");
  }
}
