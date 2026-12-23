package com.smartdesk.exception;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;

@RestControllerAdvice
class ApiExceptionHandler {
  record ErrorBody(Instant timestamp,int status,String error,String message,Map<String,String> fields){}
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e){
    Map<String,String> fields=new LinkedHashMap<>();
    e.getBindingResult().getFieldErrors().forEach(x->fields.putIfAbsent(x.getField(),x.getDefaultMessage()));
    return body(HttpStatus.BAD_REQUEST,"Validation failed",fields);
  }
  @ExceptionHandler({IllegalArgumentException.class,DataIntegrityViolationException.class})
  ResponseEntity<ErrorBody> bad(Exception e){return body(HttpStatus.BAD_REQUEST,e.getMessage(),Map.of());}
  @ExceptionHandler(EntityNotFoundException.class)
  ResponseEntity<ErrorBody> missing(Exception e){return body(HttpStatus.NOT_FOUND,e.getMessage(),Map.of());}
  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ErrorBody> denied(Exception e){return body(HttpStatus.FORBIDDEN,"Access denied",Map.of());}
  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<ErrorBody> unauthenticated(Exception e){return body(HttpStatus.UNAUTHORIZED,"Invalid email or password",Map.of());}
  @ExceptionHandler(TooManyAttemptsException.class)
  ResponseEntity<ErrorBody> tooMany(TooManyAttemptsException e){
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER,String.valueOf(e.getRetryAfterSeconds()))
      .body(new ErrorBody(Instant.now(),429,HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),e.getMessage(),Map.of()));
  }
  private ResponseEntity<ErrorBody> body(HttpStatus s,String m,Map<String,String> f){
    return ResponseEntity.status(s).body(new ErrorBody(Instant.now(),s.value(),s.getReasonPhrase(),m,f));
  }
}
