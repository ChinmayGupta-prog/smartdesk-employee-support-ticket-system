package com.smartdesk.repository;

import com.smartdesk.entity.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface UserRepository extends JpaRepository<User, Long> {
  Optional<User> findByEmailIgnoreCase(String email);

  Optional<User> findByEmployeeIdAndEmailIgnoreCase(String employeeId, String email);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByEmployeeId(String employeeId);

  boolean existsByRole(Role role);

  List<User> findByRoleAndActiveTrue(Role role);

  @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.id in :ids")
  List<User> lockAllById(Collection<Long> ids);
}
