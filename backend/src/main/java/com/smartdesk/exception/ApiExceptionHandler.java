package com.smartdesk.exception;

import jakarta.persistence.EntityNotFoundException;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
class ApiExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  record ErrorBody(
      Instant timestamp, int status, String error, String message, Map<String, String> fields) {}

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e) {
    Map<String, String> fields = new LinkedHashMap<>();
    e.getBindingResult()
        .getFieldErrors()
        .forEach(x -> fields.putIfAbsent(x.getField(), x.getDefaultMessage()));
    return body(HttpStatus.BAD_REQUEST, "Validation failed", fields);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  ResponseEntity<ErrorBody> bad(Exception e) {
    return body(HttpStatus.BAD_REQUEST, e.getMessage(), Map.of());
  }

  // The database text contains SQL, table names and values, so it goes to the log and never to the
  // browser.
  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<ErrorBody> rejectedByDatabase(Exception e) {
    log.warn("The database rejected a change", e);
    return body(
        HttpStatus.BAD_REQUEST,
        "This could not be saved. A value may already be in use or be too long",
        Map.of());
  }

  @ExceptionHandler(OptimisticLockingFailureException.class)
  ResponseEntity<ErrorBody> changedMeanwhile(Exception e) {
    return body(
        HttpStatus.CONFLICT,
        "This was just changed by someone else. Refresh and try again",
        Map.of());
  }

  @ExceptionHandler(PropertyReferenceException.class)
  ResponseEntity<ErrorBody> unknownSort(PropertyReferenceException e) {
    return body(HttpStatus.BAD_REQUEST, "Cannot sort by '" + e.getPropertyName() + "'", Map.of());
  }

  @ExceptionHandler(EntityNotFoundException.class)
  ResponseEntity<ErrorBody> missing(Exception e) {
    return body(HttpStatus.NOT_FOUND, e.getMessage(), Map.of());
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ErrorBody> denied(Exception e) {
    return body(HttpStatus.FORBIDDEN, "Access denied", Map.of());
  }

  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<ErrorBody> unauthenticated(Exception e) {
    return body(HttpStatus.UNAUTHORIZED, "Invalid email or password", Map.of());
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ErrorBody> unreadable(Exception e) {
    return body(
        HttpStatus.BAD_REQUEST, "The request body is missing or is not valid JSON", Map.of());
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ResponseEntity<ErrorBody> wrongType(MethodArgumentTypeMismatchException e) {
    return body(
        HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + e.getName() + "'", Map.of());
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<ErrorBody> tooLarge(Exception e) {
    return body(
        HttpStatus.PAYLOAD_TOO_LARGE, "The file is too large. The maximum size is 10 MB", Map.of());
  }

  // Last resort. Standard Spring web errors (unknown URL, wrong method, ...) keep their own status;
  // anything else is a server error.
  @ExceptionHandler(Exception.class)
  ResponseEntity<ErrorBody> unexpected(Exception e) {
    if (e instanceof ErrorResponse er) {
      HttpStatus s = HttpStatus.valueOf(er.getStatusCode().value());
      return body(
          s,
          s == HttpStatus.NOT_FOUND
              ? "The requested resource was not found"
              : er.getBody().getDetail(),
          Map.of());
    }
    log.error("Unexpected error", e);
    return body(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Something went wrong on our side. Please try again later",
        Map.of());
  }

  @ExceptionHandler(TooManyAttemptsException.class)
  ResponseEntity<ErrorBody> tooMany(TooManyAttemptsException e) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
        .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()))
        .body(
            new ErrorBody(
                Instant.now(),
                429,
                HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                e.getMessage(),
                Map.of()));
  }

  private ResponseEntity<ErrorBody> body(HttpStatus s, String m, Map<String, String> f) {
    return ResponseEntity.status(s)
        .body(new ErrorBody(Instant.now(), s.value(), s.getReasonPhrase(), m, f));
  }
}
