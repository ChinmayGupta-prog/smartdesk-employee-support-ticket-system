package com.smartdesk.repository; import com.smartdesk.entity.StatusHistory; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface StatusHistoryRepository extends JpaRepository<StatusHistory,Long>{List<StatusHistory> findByTicketIdOrderByChangedAt(Long id);}
