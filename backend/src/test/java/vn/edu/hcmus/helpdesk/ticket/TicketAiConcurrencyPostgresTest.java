package vn.edu.hcmus.helpdesk.ticket;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.hcmus.helpdesk.common.ai.JsonChatPort;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.*;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.hikari.maximum-pool-size=1", "spring.datasource.hikari.minimum-idle=1",
        // Flyway needs its own connections for migration and schema history locking during startup.
        "spring.flyway.url=${spring.datasource.url}", "spring.flyway.user=${spring.datasource.username}",
        "spring.flyway.password=${spring.datasource.password}"
})
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class TicketAiConcurrencyPostgresTest {
    @Autowired TicketApplicationService tickets;
    @Autowired TicketSummaryService summaries;
    private final java.util.List<UUID> staffIds = new java.util.ArrayList<>();
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper mapper;
    @MockBean JsonChatPort chat;
    private final ActorPrincipal customer = new ActorPrincipal(UUID.randomUUID(), "fixture@example.test", UserRole.CUSTOMER, true);

    @BeforeEach
    void createCustomer() {
        db.update("insert into users(id, email, password_hash, full_name, role) values (?, ?, 'fixture', 'Customer', 'CUSTOMER')",
                customer.userId(), customer.userId() + "@example.test");
    }

    @AfterEach
    void cleanUp() {
        db.update("delete from ticket_events where ticket_id in (select id from tickets where requester_id = ?)", customer.userId());
        db.update("delete from ticket_messages where ticket_id in (select id from tickets where requester_id = ?)", customer.userId());
        db.update("delete from tickets where requester_id = ?", customer.userId());
        db.update("delete from users where id = ?", customer.userId());
        staffIds.forEach(staff -> db.update("delete from users where id = ?", staff));
    }

    @Test
    void slowTriageLeavesTheOnlyDatabaseConnectionAvailable() throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        when(chat.complete(any(), any(), any(), anyInt(), any())).thenAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            started.countDown();
            assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            return mapper.createObjectNode().put("category", "Khác").put("priority", "NORMAL");
        });
        try (var pool = Executors.newFixedThreadPool(2)) {
            var create = pool.submit(() -> tickets.createTicket(customer, "Nồi cơm điện", "Nồi cơm điện nấu sống."));
            try {
                assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
                var query = pool.submit(() -> db.queryForObject("select 1", Integer.class));
                assertThat(query.get(5, TimeUnit.SECONDS)).isOne();
            } finally {
                release.countDown();
            }
            assertThat(create.get(5, TimeUnit.SECONDS).status()).isEqualTo(TicketStatus.OPEN);
        }
    }

    @Test
    void simultaneousStaffRequestsShareTheSummaryAndTheFirstCachedValueWins() throws Exception {
        when(chat.complete(any(), any(), any(), anyInt(), any())).thenReturn(mapper.readTree("{\"category\":\"TV\",\"priority\":\"NORMAL\"}"));
        UUID id = tickets.createTicket(customer, "TV mất tiếng", "TV bị mất tiếng khi xem.").id();
        reset(chat);
        var agent = new ActorPrincipal(UUID.randomUUID(), "agent@example.test", UserRole.AGENT, true);
        var admin = new ActorPrincipal(UUID.randomUUID(), "admin@example.test", UserRole.ADMIN, true);
        for (var staff : java.util.List.of(agent, admin)) {
            db.update("insert into users(id,email,password_hash,full_name,role) values (?,?, 'fixture', ?,?)",
                    staff.userId(), staff.userId()+"@example.test", staff.role().name(), staff.role().name());
            staffIds.add(staff.userId());
        }
        var start = new CyclicBarrier(2);
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        when(chat.complete(any(), any(), any(), anyInt(), any())).thenAnswer(invocation -> {
            entered.countDown();
            assertThat(release.await(10, TimeUnit.SECONDS)).isTrue();
            return mapper.readTree("{\"summary\":\"TV mất tiếng\",\"keyPoints\":[],\"nextAction\":null}");
        });
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return summaries.summarize(agent, id); });
            var second = pool.submit(() -> { start.await(5, TimeUnit.SECONDS); return summaries.summarize(admin, id); });
            try {
                assertThat(entered.await(5, TimeUnit.SECONDS)).isTrue();
            } finally {
                release.countDown();
            }
            assertThat(first.get(5, TimeUnit.SECONDS)).isEqualTo(second.get(5, TimeUnit.SECONDS));
        }
        verify(chat, times(1)).complete(any(), any(), any(), anyInt(), any());
        assertThat(summaries.summarize(admin, id).summary()).isEqualTo("TV mất tiếng");
    }
}
