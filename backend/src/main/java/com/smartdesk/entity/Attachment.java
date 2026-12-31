package com.smartdesk.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "attachments")
public class Attachment {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ticket_id")
  public Ticket ticket;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "uploaded_by")
  public User uploadedBy;

  @Column(name = "original_name")
  public String originalName;

  @Column(name = "stored_name")
  public String storedName;

  @Column(name = "content_type")
  public String contentType;

  @Column(name = "size_bytes")
  public long sizeBytes;

  @Column(name = "created_at")
  public Instant createdAt = Instant.now();

  protected Attachment() {}

  public Attachment(Ticket t, User u, String o, String s, String c, long z) {
    ticket = t;
    uploadedBy = u;
    originalName = o;
    storedName = s;
    contentType = c;
    sizeBytes = z;
  }
}
