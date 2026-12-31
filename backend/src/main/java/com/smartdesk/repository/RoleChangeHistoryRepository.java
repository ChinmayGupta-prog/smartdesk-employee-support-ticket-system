package com.smartdesk.repository;

import com.smartdesk.entity.RoleChangeHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleChangeHistoryRepository extends JpaRepository<RoleChangeHistory, Long> {
  List<RoleChangeHistory> findByUserIdOrderByChangedAtDesc(Long userId);
}
