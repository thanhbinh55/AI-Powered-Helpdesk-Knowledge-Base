package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketEvent;

public interface TicketEventRepository extends JpaRepository<TicketEvent, UUID> {
    List<TicketEvent> findByTicketIdOrderByCreatedAtAscIdAsc(UUID ticketId);
}
