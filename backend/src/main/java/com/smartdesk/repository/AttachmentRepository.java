package com.smartdesk.repository;

import com.smartdesk.entity.Attachment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
  List<Attachment> findByTicketId(Long id);
}
