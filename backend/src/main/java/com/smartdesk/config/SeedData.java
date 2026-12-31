package com.smartdesk.config;

import com.smartdesk.entity.*;
import com.smartdesk.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@org.springframework.context.annotation.Profile("dev")
class SeedData {
  @Bean
  CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
    return args -> {
      seed(
          users,
          encoder,
          "Demo Employee",
          "EMP-001",
          "Engineering",
          "employee@smartdesk.local",
          Role.EMPLOYEE);
      seed(
          users,
          encoder,
          "Demo Agent",
          "AGT-001",
          "IT Support",
          "agent@smartdesk.local",
          Role.SUPPORT_AGENT);
      seed(
          users,
          encoder,
          "Demo Administrator",
          "ADM-001",
          null,
          "admin@smartdesk.local",
          Role.ADMIN);
    };
  }

  private void seed(
      UserRepository users,
      PasswordEncoder encoder,
      String name,
      String id,
      String dept,
      String email,
      Role role) {
    if (!users.existsByEmailIgnoreCase(email)) {
      users.save(new User(name, id, dept, email, encoder.encode("SmartDesk@123"), role));
    }
  }
}
