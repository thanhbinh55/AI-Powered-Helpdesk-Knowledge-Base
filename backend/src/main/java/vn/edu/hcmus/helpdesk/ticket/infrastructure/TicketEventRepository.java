package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketEvent;

public interface TicketEventRepository extends JpaRepository<TicketEvent, UUID> {
    List<TicketEvent> findByTicketIdOrderByCreatedAtAscIdAsc(UUID ticketId);

    @Query(value = "SELECT id, full_name FROM users WHERE id IN (:ids) AND enabled AND role = 'AGENT'", nativeQuery = true)
    List<Object[]> findEnabledAgentNames(@Param("ids") Collection<UUID> ids);

    @Query(value = "SELECT id, full_name FROM users WHERE id IN (:ids)", nativeQuery = true)
    List<Object[]> findUserNamesByIds(@Param("ids") Collection<UUID> ids);
}
