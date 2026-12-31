package com.smartdesk.repository;

import com.smartdesk.entity.StatusHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
  List<StatusHistory> findByTicketIdOrderByChangedAt(Long id);
}
