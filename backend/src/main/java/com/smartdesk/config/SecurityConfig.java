package com.smartdesk.config;

import com.smartdesk.entity.User;
import com.smartdesk.repository.UserRepository;
import com.smartdesk.service.JwtService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableMethodSecurity
class SecurityConfig {
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  SecurityFilterChain chain(HttpSecurity http, JwtFilter jwt) throws Exception {
    return http.csrf(c -> c.disable())
        .cors(c -> {})
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(e ->
            e.authenticationEntryPoint((request, response, exception) ->
                    response.sendError(HttpStatus.UNAUTHORIZED.value(), "Authentication required"))
                .accessDeniedHandler((request, response, exception) ->
                    response.sendError(HttpStatus.FORBIDDEN.value(), "Access denied")))
        .authorizeHttpRequests(a ->
            a.requestMatchers(HttpMethod.OPTIONS, "/**")
                .permitAll()
                .requestMatchers(
                    "/api/v1/auth/**",
                    "/api/v1/health",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/error")
                .permitAll()
                .anyRequest()
                .authenticated())
        .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  // Websites that may call this API from a browser: the real frontend, plus local addresses in the
  // dev profile only.
  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${app.frontend-origin}") String origin,
      @Value("${app.local-origins}") List<String> localOrigins) {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOriginPatterns(Stream.concat(Stream.of(origin), localOrigins.stream()).toList());
    c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    c.setAllowedHeaders(List.of("*"));
    c.setExposedHeaders(List.of("Content-Disposition"));
    c.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource s = new UrlBasedCorsConfigurationSource();
    s.registerCorsConfiguration("/**", c);
    return s;
  }
}

@Component
class JwtFilter extends OncePerRequestFilter {
  private final JwtService jwt;
  private final UserRepository users;

  JwtFilter(JwtService j, UserRepository u) {
    jwt = j;
    users = u;
  }

  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String h = req.getHeader(HttpHeaders.AUTHORIZATION);
    if (h != null
        && h.startsWith("Bearer ")
        && SecurityContextHolder.getContext().getAuthentication() == null) {
      try {
        User u = users.findByEmailIgnoreCase(jwt.subject(h.substring(7))).orElseThrow();
        if (u.active) {
          Authentication a =
              new UsernamePasswordAuthenticationToken(
                  u.email, null, List.of(new SimpleGrantedAuthority("ROLE_" + u.role)));
          SecurityContextHolder.getContext().setAuthentication(a);
        }
      } catch (Exception ignored) {
      }
    }
    chain.doFilter(req, res);
  }
}
