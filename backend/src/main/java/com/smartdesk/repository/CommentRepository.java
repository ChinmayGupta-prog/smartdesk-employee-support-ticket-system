package com.smartdesk.repository; import com.smartdesk.entity.Comment; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface CommentRepository extends JpaRepository<Comment,Long>{List<Comment> findByTicketIdOrderByCreatedAt(Long id);}
