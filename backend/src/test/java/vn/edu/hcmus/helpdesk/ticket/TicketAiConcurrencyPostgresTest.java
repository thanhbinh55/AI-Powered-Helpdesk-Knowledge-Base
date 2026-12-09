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

import static org.assertj.core.api.Assertions.*;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.ticket.domain.MessageVisibility;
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

    private ActorPrincipal staff(UserRole role) {
        UUID id = UUID.randomUUID();
        String email = id + "@example.test";
        db.update("insert into users(id,email,password_hash,full_name,role) values (?,?, 'fixture', ?,?)",
                id, email, role.name(), role.name());
        staffIds.add(id);
        return new ActorPrincipal(id, email, role, true);
    }

    @Test
    void corruptCacheIsRebuiltFromPublicInputEvenIfAnInternalNoteArrivesDuringGeneration() throws Exception {
        UUID id = tickets.createTicket(customer, "Máy giặt bị lỗi", "Customer báo máy ngừng chạy").id();
        var agent = staff(UserRole.AGENT);
        tickets.claimTicket(agent, id, 0);
        db.update("update tickets set ai_summary_version=version, ai_summary='{' where id=?", id);
        when(chat.complete(any(), any(), any(), eq(450), any())).thenAnswer(call -> {
            assertThat(call.getArgument(1, Object.class).toString()).doesNotContain("Customer", "Tài liệu nội bộ");
            tickets.addMessage(agent, id, "Tài liệu nội bộ", MessageVisibility.INTERNAL);
            var result = mapper.createObjectNode().put("summary", "<b>Customer</b> [hướng dẫn](https://example.test/path) " + (char) 0
                    + " fixture@example.test " + "x".repeat(1000)).put("nextAction", "y".repeat(400));
            var points = result.putArray("keyPoints");
            for (int i = 0; i < 10; i++) points.add("z".repeat(400));
            return result;
        });
        var result = summaries.summarize(agent, id);
        assertThat(result.summary()).hasSizeLessThanOrEqualTo(900)
                .doesNotContain("Customer", "<b>", "example.test", String.valueOf((char) 0));
        assertThat(result.nextAction()).hasSizeLessThanOrEqualTo(300);
        assertThat(result.keyPoints()).hasSize(6).allSatisfy(point -> assertThat(point).hasSizeLessThanOrEqualTo(300));
        assertThat(summaries.summarize(agent, id)).isEqualTo(result);
        assertThat(db.queryForObject("select ai_summary_version from tickets where id=?", Long.class, id)).isEqualTo(2);
        verify(chat, times(1)).complete(any(), any(), any(), eq(450), any());
    }

    @Test
    void disabledStaffCannotPublishACompletedSummary() {
        UUID id = tickets.createTicket(customer, "Tivi mất tiếng", "Âm thanh của TV bị mất.").id();
        var admin = staff(UserRole.ADMIN);
        when(chat.complete(any(), any(), any(), eq(450), any())).thenAnswer(call -> {
            db.update("update users set enabled=false where id=?", admin.userId());
            return mapper.readTree("{\"summary\":\"TV mất tiếng\",\"keyPoints\":[],\"nextAction\":null}");
        });
        assertThatThrownBy(() -> summaries.summarize(admin, id)).isInstanceOf(AppException.class);
        assertThat(db.queryForObject("select ai_summary from tickets where id=?", String.class, id)).isNull();
    }

    @Test
    void simultaneousStaffRequestsShareTheSummaryAndTheFirstCachedValueWins() throws Exception {
        when(chat.complete(any(), any(), any(), anyInt(), any())).thenReturn(mapper.readTree("{\"category\":\"TV\",\"priority\":\"NORMAL\"}"));
        UUID id = tickets.createTicket(customer, "TV mất tiếng", "TV bị mất tiếng khi xem.").id();
        reset(chat);
        var agent = staff(UserRole.AGENT);
        var admin = staff(UserRole.ADMIN);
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
