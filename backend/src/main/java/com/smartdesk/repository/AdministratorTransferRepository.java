package com.smartdesk.repository;

import com.smartdesk.entity.AdministratorTransfer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministratorTransferRepository
    extends JpaRepository<AdministratorTransfer, Long> {
  List<AdministratorTransfer> findAllByOrderByTransferredAtDesc();

  boolean existsByNewAdministratorId(Long userId);

  boolean existsByPreviousAdministratorId(Long userId);
}
