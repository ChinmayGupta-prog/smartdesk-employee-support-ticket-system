package com.smartdesk.repository;

import com.smartdesk.entity.Comment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {
  List<Comment> findByTicketIdOrderByCreatedAt(Long id);
}
