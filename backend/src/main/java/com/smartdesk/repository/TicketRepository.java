package com.smartdesk.repository;

import com.smartdesk.entity.Ticket;
import org.springframework.data.jpa.repository.*;

public interface TicketRepository
    extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {}
