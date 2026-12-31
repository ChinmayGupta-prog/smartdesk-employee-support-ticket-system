package com.smartdesk.dto;

import com.smartdesk.entity.Comment;
import java.time.Instant;

public record CommentView(Long id, UserView author, String body, Instant createdAt) {
  public static CommentView of(Comment c) {
    return new CommentView(c.id, UserView.of(c.author), c.body, c.createdAt);
  }
}
