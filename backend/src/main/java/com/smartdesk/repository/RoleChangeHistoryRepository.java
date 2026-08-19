package com.smartdesk.repository; import com.smartdesk.entity.RoleChangeHistory; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface RoleChangeHistoryRepository extends JpaRepository<RoleChangeHistory,Long>{List<RoleChangeHistory> findByUserIdOrderByChangedAtDesc(Long userId);}
