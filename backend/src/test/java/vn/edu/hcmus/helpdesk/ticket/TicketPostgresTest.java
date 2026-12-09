package vn.edu.hcmus.helpdesk.ticket;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.*;
import vn.edu.hcmus.helpdesk.ticket.domain.*;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest(properties = "app.security.allow-dev-actor-headers=true")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class TicketPostgresTest {
    @Autowired TicketApplicationService service;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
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
        race(command(agent, post(path("/claim")), "{\"version\":0}"),
                command(otherAgent, post(path("/claim")), "{\"version\":0}"));
        assertThat(service.listEvents(admin, id)).extracting(TicketEventDto::eventType)
                .containsExactly(TicketEventType.TICKET_CREATED, TicketEventType.CLAIMED);
        assertThat(service.getTicket(admin, id).version()).isEqualTo(1);
    }

    @Test
    void adminCanCloseResolvedTicketButCannotReopenIt() {
        service.claimTicket(agent, id, 0);
        assertThatThrownBy(() -> service.transitionTicket(admin, id, TicketAction.CLOSE, 1))
                .isInstanceOf(AppException.class);
        var resolved = service.transitionTicket(agent, id, TicketAction.RESOLVE, 1);
        assertThatThrownBy(() -> service.transitionTicket(agent, id, TicketAction.CLOSE, resolved.version()))
                .isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.transitionTicket(admin, id, TicketAction.REOPEN, resolved.version()))
                .isInstanceOf(AppException.class);
        var closed = service.transitionTicket(admin, id, TicketAction.CLOSE, resolved.version());
        assertThat(closed.status()).isEqualTo(TicketStatus.CLOSED);
        assertThat(closed.closedAt()).isNotNull();
        assertThat(service.listEvents(admin, id)).last().satisfies(event ->
                assertThat(event.actorId()).isEqualTo(admin.userId()));
    }

    @Test
    void ticketsCarryTheNamesOfBothPeople() {
        assertThat(service.getTicket(customer, id).assignedAgentName()).isNull();
        service.claimTicket(agent, id, 0);
        assertThat(service.listTickets(agent, null, "me", null, 0, 20).data()).singleElement().satisfies(t -> {
            assertThat(t.requesterName()).isEqualTo("CUSTOMER");
            assertThat(t.assignedAgentName()).isEqualTo("AGENT");
        });
    }

    @Test
    void assignmentAndTransitionsRejectConcurrentVersions() throws Exception {
        String assignment = "{\"assignedAgentId\":\"%s\",\"version\":0}";
        race(command(admin, patch(path("/assignment")), assignment.formatted(agent.userId())),
                command(admin, patch(path("/assignment")), assignment.formatted(otherAgent.userId())));
        race(command(admin, post(path("/transitions")), "{\"action\":\"REQUEST_INFO\",\"version\":1,\"question\":\"Mẫu TV nào?\"}"),
                command(admin, post(path("/transitions")), "{\"action\":\"RESOLVE\",\"version\":1}"));
        assertThat(service.getTicket(admin, id).version()).isEqualTo(2);
    }

    private String path(String suffix) {
        return "/api/v1/tickets/" + id + suffix;
    }

    private MockHttpServletRequestBuilder command(ActorPrincipal actor, MockHttpServletRequestBuilder request, String body) {
        return request.header("X-Actor-Id", actor.userId()).header("X-Actor-Role", actor.role().name())
                .contentType("application/json").content(body);
    }

    private void race(MockHttpServletRequestBuilder first, MockHttpServletRequestBuilder second) throws Exception {
        var start = new CyclicBarrier(2);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var a = workers.submit(() -> compete(start, first));
            var b = workers.submit(() -> compete(start, second));
            assertThat(List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        }
    }

    private int compete(CyclicBarrier start, MockHttpServletRequestBuilder change) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        var response = mvc.perform(change);
        var result = response.andReturn();
        int status = result.getResponse().getStatus();
        assertThat(status).as("resolved exception: %s", result.getResolvedException()).isIn(200, 409);
        if (status == 409) response.andExpect(jsonPath("$.error.code").value("TICKET_VERSION_CONFLICT"));
        return status;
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
        assertThatThrownBy(() -> service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 2, "  "))
                .isInstanceOf(AppException.class);
        assertThat(service.getTicket(customer, id).status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(service.listMessages(customer, id)).hasSize(1);
        var waiting = service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 2, "Mẫu TV nào?");
        assertThat(waiting.status()).isEqualTo(TicketStatus.WAITING_CUSTOMER);
        assertThat(service.listMessages(customer, id)).last().satisfies(m ->
                assertThat(m.getBody()).isEqualTo("Mẫu TV nào?"));
        service.addMessage(customer, id, "Đã kiểm tra lại.", MessageVisibility.PUBLIC);
        var resumed = service.getTicket(customer, id);
        assertThat(resumed.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(resumed.version()).isEqualTo(waiting.version() + 1);
        assertThat(service.listEvents(admin, id)).last().satisfies(event -> {
            assertThat(event.oldValue()).containsEntry("status", "WAITING_CUSTOMER");
            assertThat(event.newValue()).containsEntry("status", "IN_PROGRESS");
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
    void customerTimelineShowsOnlyStatusChangesOnTheirOwnTicket() throws Exception {
        service.assignTicket(admin, id, agent.userId(), 0);
        service.assignTicket(admin, id, otherAgent.userId(), 1);
        service.transitionTicket(otherAgent, id, TicketAction.RESOLVE, 2);
        service.transitionTicket(customer, id, TicketAction.REOPEN, 3);
        var changes = service.customerStatusChanges(customer, id);
        assertThat(changes).extracting(change -> change.getStatus())
                .containsExactly("IN_PROGRESS", "RESOLVED", "IN_PROGRESS");
        mvc.perform(command(customer, get(path("/status-changes")), ""))
                .andExpect(jsonPath("$.data[0].createdAt").isString())
                .andExpect(jsonPath("$.data[0].id").isString())
                .andExpect(jsonPath("$.data[0].length()").value(3));
        var stranger = user(UserRole.CUSTOMER);
        assertThatThrownBy(() -> service.customerStatusChanges(stranger, id)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.listEvents(customer, id)).isInstanceOf(AppException.class);
    }

    @Test
    void reassignmentRevokesAccessAndPreservesWaitingState() {
        service.assignTicket(admin, id, agent.userId(), 0);
        service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 1, "Mẫu TV nào?");
        assertThat(service.assignTicket(admin, id, otherAgent.userId(), 2).status()).isEqualTo(TicketStatus.WAITING_CUSTOMER);
        assertThatThrownBy(() -> service.getForSuggestion(id, agent)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.listMessages(agent, id)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.listEvents(customer, id)).isInstanceOf(AppException.class);
        assertThat(service.listTickets(agent, null, null, service.getTicket(admin, id).ticketNumber(), 0, 20).data()).isEmpty();
        var stranger = user(UserRole.CUSTOMER);
        assertThatThrownBy(() -> service.getTicket(stranger, id)).isInstanceOf(AppException.class);
        assertThat(service.listTickets(stranger, null, null, null, 0, 20).data()).isEmpty();
    }
}
