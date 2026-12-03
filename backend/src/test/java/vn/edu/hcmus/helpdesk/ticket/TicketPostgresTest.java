package vn.edu.hcmus.helpdesk.ticket;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.*;
import vn.edu.hcmus.helpdesk.ticket.domain.*;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class TicketPostgresTest {
    @Autowired TicketApplicationService service;
    @Autowired JdbcTemplate db;
    private final List<UUID> users = new ArrayList<>();
    private ActorPrincipal customer, agent, otherAgent, admin;
    private UUID id;

    @BeforeEach
    void openTicket() {
        customer = user(UserRole.CUSTOMER);
        agent = user(UserRole.AGENT);
        otherAgent = user(UserRole.AGENT);
        admin = user(UserRole.ADMIN);
        var ticket = service.createTicket(customer, "Thiết bị mất tiếng", "TV không có âm thanh.");
        id = ticket.id();
        assertThat(ticket.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.priority()).isEqualTo(TicketPriority.NORMAL);
        assertThat(ticket.version()).isZero();
        assertThat(service.listMessages(customer, id)).singleElement()
                .satisfies(m -> assertThat(m.getBody()).isEqualTo("TV không có âm thanh."));
    }

    private ActorPrincipal user(UserRole role) {
        UUID userId = UUID.randomUUID();
        String email = userId + "@example.test";
        db.update("insert into users (id,email,password_hash,full_name,role) values (?,?,?,?,?)",
                userId, email, "fixture", role.name(), role.name());
        users.add(userId);
        return new ActorPrincipal(userId, email, role, true);
    }

    @AfterEach
    void removeFixtures() {
        db.update("delete from ticket_events where ticket_id = ?", id);
        db.update("delete from ticket_messages where ticket_id = ?", id);
        db.update("delete from tickets where id = ?", id);
        users.forEach(user -> db.update("delete from users where id = ?", user));
    }

    @Test
    void onlyOneAgentClaimsAndOnlyOneEventCommits() throws Exception {
        race(() -> service.claimTicket(agent, id, 0), () -> service.claimTicket(otherAgent, id, 0));
        assertThat(service.listEvents(admin, id)).extracting(TicketEvent::getEventType)
                .containsExactly(TicketEventType.TICKET_CREATED, TicketEventType.CLAIMED);
        assertThat(service.getTicket(admin, id).version()).isEqualTo(1);
    }

    @Test
    void assignmentAndTransitionsRejectConcurrentVersions() throws Exception {
        race(() -> service.assignTicket(admin, id, agent.userId(), 0),
                () -> service.assignTicket(admin, id, otherAgent.userId(), 0));
        race(() -> service.transitionTicket(admin, id, TicketAction.WAIT_CUSTOMER, 1),
                () -> service.transitionTicket(admin, id, TicketAction.RESOLVE, 1));
        assertThat(service.getTicket(admin, id).version()).isEqualTo(2);
    }

    private void race(Supplier<TicketDto> first, Supplier<TicketDto> second) throws Exception {
        var start = new CyclicBarrier(2);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var a = workers.submit(() -> compete(start, first));
            var b = workers.submit(() -> compete(start, second));
            assertThat(List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("OK", "TICKET_VERSION_CONFLICT");
        }
    }

    private String compete(CyclicBarrier start, Supplier<TicketDto> change) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            change.get();
            return "OK";
        } catch (AppException ex) {
            return ex.getErrorCode().name();
        } catch (org.springframework.dao.OptimisticLockingFailureException ex) {
            // GlobalExceptionHandler maps the failed Hibernate version predicate to this API code.
            return "TICKET_VERSION_CONFLICT";
        }
    }

    @Test
    void notesStayPrivateAndCustomerReplyResumesWaitingTicket() {
        service.claimTicket(agent, id, 0);
        service.addMessage(agent, id, "Ghi chú riêng", MessageVisibility.INTERNAL);
        assertThat(service.listMessages(agent, id)).hasSize(2);
        assertThat(service.listMessages(customer, id)).hasSize(1);
        assertThat(service.getForSuggestion(id, agent).publicMessages()).singleElement()
                .satisfies(m -> assertThat(m.authorRole()).isEqualTo(UserRole.CUSTOMER));
        assertThatThrownBy(() -> service.addMessage(customer, id, "Ghi chú", MessageVisibility.INTERNAL))
                .isInstanceOf(AppException.class);
        var waiting = service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 2);
        service.addMessage(customer, id, "Đã kiểm tra lại.", MessageVisibility.PUBLIC);
        var resumed = service.getTicket(customer, id);
        assertThat(resumed.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(resumed.version()).isEqualTo(waiting.version() + 1);
        assertThat(service.listEvents(admin, id)).last().satisfies(event -> {
            assertThat(event.getOldValue()).containsEntry("status", "WAITING_CUSTOMER");
            assertThat(event.getNewValue()).containsEntry("status", "IN_PROGRESS");
        });
        var resolved = service.transitionTicket(agent, id, TicketAction.RESOLVE, resumed.version());
        assertThatThrownBy(() -> service.addMessage(agent, id, "Thêm", MessageVisibility.INTERNAL))
                .isInstanceOf(AppException.class);
        var reopened = service.transitionTicket(customer, id, TicketAction.REOPEN, resolved.version());
        assertThat(reopened.resolvedAt()).isNull();
        resolved = service.transitionTicket(agent, id, TicketAction.RESOLVE, reopened.version());
        assertThat(service.transitionTicket(customer, id, TicketAction.CLOSE, resolved.version()).closedAt()).isNotNull();
        assertThatThrownBy(() -> service.addMessage(customer, id, "Thêm", MessageVisibility.PUBLIC))
                .isInstanceOf(AppException.class);
    }

    @Test
    void reassignmentRevokesAccessAndPreservesWaitingState() {
        service.assignTicket(admin, id, agent.userId(), 0);
        service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 1);
        assertThat(service.assignTicket(admin, id, otherAgent.userId(), 2).status()).isEqualTo(TicketStatus.WAITING_CUSTOMER);
        assertThatThrownBy(() -> service.getForSuggestion(id, agent)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.listMessages(agent, id)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.listEvents(customer, id)).isInstanceOf(AppException.class);
        assertThat(service.listTickets(agent, null, null, id.toString(), 0, 20).data()).isEmpty();
        var stranger = user(UserRole.CUSTOMER);
        assertThatThrownBy(() -> service.getTicket(stranger, id)).isInstanceOf(AppException.class);
        assertThat(service.listTickets(stranger, null, null, null, 0, 20).data()).isEmpty();
    }
}
