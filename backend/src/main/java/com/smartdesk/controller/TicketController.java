package com.smartdesk.controller;

import com.smartdesk.dto.*;
import com.smartdesk.entity.*;
import com.smartdesk.service.TicketService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tickets")
class TicketController {
  private final TicketService service;

  TicketController(TicketService s) {
    service = s;
  }

  @PostMapping
  ResponseEntity<TicketView> create(@Valid @RequestBody CreateTicketRequest r) {
    return ResponseEntity.status(201).body(service.create(r));
  }

  @GetMapping
  Page<TicketView> list(
      @RequestParam(required = false) TicketStatus status,
      @RequestParam(required = false) Priority priority,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) String query,
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable p) {
    return service.list(status, priority, categoryId, query, p);
  }

  @GetMapping("/stats")
  Map<TicketStatus, Long> stats() {
    return service.stats();
  }

  @GetMapping("/{id}")
  TicketView get(@PathVariable Long id) {
    return service.get(id);
  }

  @PostMapping("/{id}/assign")
  TicketView assign(@PathVariable Long id, @Valid @RequestBody AssignRequest r) {
    return service.assign(id, r.agentId());
  }

  @PostMapping("/{id}/transition")
  TicketView transition(@PathVariable Long id, @Valid @RequestBody TransitionRequest r) {
    return service.transition(id, r);
  }

  @PostMapping("/{id}/comments")
  TicketView comment(@PathVariable Long id, @Valid @RequestBody CommentRequest r) {
    return service.comment(id, r.body());
  }
}
