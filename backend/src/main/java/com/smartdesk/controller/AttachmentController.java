package com.smartdesk.controller;

import com.smartdesk.dto.AttachmentView;
import com.smartdesk.entity.*;
import com.smartdesk.repository.*;
import com.smartdesk.service.TicketService;
import jakarta.persistence.EntityNotFoundException;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
class AttachmentController {
  private static final Set<String> TYPES =
      Set.of(
          "application/pdf",
          "image/png",
          "image/jpeg",
          "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
          "text/plain");
  private static final Set<String> EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "docx", "txt");
  private final Path root;
  private final TicketRepository tickets;
  private final AttachmentRepository attachments;
  private final TicketService service;

  AttachmentController(
      @Value("${app.upload-dir}") String dir,
      TicketRepository t,
      AttachmentRepository a,
      TicketService s)
      throws IOException {
    root = Paths.get(dir).toAbsolutePath().normalize();
    Files.createDirectories(root);
    tickets = t;
    attachments = a;
    service = s;
  }

  @PostMapping(value = "/tickets/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @Transactional
  AttachmentView upload(@PathVariable Long id, @RequestPart("file") MultipartFile file)
      throws IOException {
    Ticket ticket =
        tickets.findById(id).orElseThrow(() -> new EntityNotFoundException("Ticket not found"));
    service.authorize(ticket);
    User user = service.current();
    if (ticket.status == TicketStatus.CLOSED) {
      throw new IllegalArgumentException("Closed tickets are read-only");
    }
    if (file.isEmpty()
        || file.getSize() > 10 * 1024 * 1024
        || !TYPES.contains(file.getContentType())) {
      throw new IllegalArgumentException("Unsupported file or file exceeds 10 MB");
    }
    String original =
        Paths.get(Objects.requireNonNullElse(file.getOriginalFilename(), "file"))
            .getFileName()
            .toString();
    // The stored name adds a 37 character prefix and the column holds 255.
    if (original.length() > 200) {
      throw new IllegalArgumentException("The file name is too long. Use 200 characters or fewer");
    }
    int dot = original.lastIndexOf('.');
    String extension = dot < 0 ? "" : original.substring(dot + 1).toLowerCase(Locale.ROOT);
    if (!EXTENSIONS.contains(extension)) {
      throw new IllegalArgumentException("Unsupported file extension");
    }
    String stored = UUID.randomUUID() + "-" + original.replaceAll("[^A-Za-z0-9._-]", "_");
    Path target = root.resolve(stored).normalize();
    if (!target.startsWith(root)) {
      throw new IllegalArgumentException("Invalid filename");
    }
    Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
    Attachment a =
        attachments.save(
            new Attachment(ticket, user, original, stored, file.getContentType(), file.getSize()));
    return new AttachmentView(a.id, a.originalName, a.contentType, a.sizeBytes, a.createdAt);
  }

  @GetMapping("/attachments/{id}")
  @Transactional(readOnly = true)
  ResponseEntity<Resource> download(@PathVariable Long id) {
    Attachment a =
        attachments
            .findById(id)
            .orElseThrow(() -> new EntityNotFoundException("Attachment not found"));
    service.authorize(a.ticket);
    Resource r = new FileSystemResource(root.resolve(a.storedName));
    if (!r.exists()) {
      throw new EntityNotFoundException("This file is no longer available");
    }
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(a.contentType))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(a.originalName).build().toString())
        .body(r);
  }
}
