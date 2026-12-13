package vn.edu.hcmus.helpdesk.ticket;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import vn.edu.hcmus.helpdesk.common.error.*;
import vn.edu.hcmus.helpdesk.common.security.*;
import vn.edu.hcmus.helpdesk.ticket.application.*;
import vn.edu.hcmus.helpdesk.ticket.domain.*;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.security.allow-dev-actor-headers=true")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class TicketPostgresTest {
    private static final String SUMMARY = "/api/v1/admin/analytics/tickets/summary";
    @Autowired TicketApplicationService service;
    @Autowired jakarta.persistence.EntityManager entityManager;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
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
        if (TestTransaction.isActive()) return; // Spring rolls back the entire fixture.
        db.update("delete from ticket_events where ticket_id = ?", id);
        db.update("delete from ticket_messages where ticket_id = ?", id);
        db.update("delete from tickets where id = ?", id);
        users.forEach(user -> db.update("delete from users where id = ?", user));
    }

    @Test
    void onlyActiveAdminsCanReadTicketAnalytics() throws Exception {
        mvc.perform(get(SUMMARY)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.data").doesNotExist());
        for (var actor : List.of(customer, agent)) {
            mvc.perform(command(actor, get(SUMMARY), "")).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
        mvc.perform(command(admin, get(SUMMARY), "").header("X-Actor-Enabled", "false"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error.code").value("ACCOUNT_DISABLED"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    @Transactional
    void analyticsCountsEveryStatusAndKeepsDisabledAndUnassignedGroups() throws Exception {
        // Isolate exact totals from any tickets already present in the test database.
        entityManager.flush();
        db.execute("create temporary table tickets (like tickets including defaults including constraints) on commit drop");
        var empty = ticketSummary();
        assertThat(empty.totalTickets()).isZero();
        assertThat(empty.byStatus()).extracting(TicketAnalyticsDto.StatusCount::status)
                .containsExactly(TicketStatus.values());
        assertThat(empty.byStatus()).extracting(TicketAnalyticsDto.StatusCount::count).containsOnly(0L);
        assertThat(empty.byAssignee()).isEmpty();
        assertThat(empty.unassignedCount()).isZero();

        db.update("update users set enabled = false where id = ?", otherAgent.userId());
        insertForAnalytics(TicketStatus.OPEN, null);
        insertForAnalytics(TicketStatus.IN_PROGRESS, agent.userId());
        insertForAnalytics(TicketStatus.WAITING_CUSTOMER, otherAgent.userId());
        insertForAnalytics(TicketStatus.RESOLVED, agent.userId());
        insertForAnalytics(TicketStatus.CLOSED, otherAgent.userId());
        insertForAnalytics(TicketStatus.CLOSED, agent.userId());
        var summary = ticketSummary();
        assertThat(summary.generatedAt()).isNotNull();
        assertThat(summary.totalTickets()).isEqualTo(6);
        assertThat(summary.byStatus()).containsExactly(
                new TicketAnalyticsDto.StatusCount(TicketStatus.OPEN, 1),
                new TicketAnalyticsDto.StatusCount(TicketStatus.IN_PROGRESS, 1),
                new TicketAnalyticsDto.StatusCount(TicketStatus.WAITING_CUSTOMER, 1),
                new TicketAnalyticsDto.StatusCount(TicketStatus.RESOLVED, 1),
                new TicketAnalyticsDto.StatusCount(TicketStatus.CLOSED, 2));
        assertThat(summary.byAssignee()).containsExactlyInAnyOrder(
                new TicketAnalyticsDto.AssigneeCount(agent.userId(), "AGENT", true, 3),
                new TicketAnalyticsDto.AssigneeCount(otherAgent.userId(), "AGENT", false, 2));
        assertThat(summary.unassignedCount()).isEqualTo(1);
    }

    private void insertForAnalytics(TicketStatus status, UUID assignee) {
        db.update("""
                insert into tickets (id, ticket_number, requester_id, subject, status, assigned_agent_id)
                values (?, nextval('ticket_number_seq')::text, ?, 'Thống kê', ?, ?)
                """, UUID.randomUUID(), customer.userId(), status.name(), assignee);
    }

    private TicketAnalyticsDto ticketSummary() throws Exception {
        var response = mvc.perform(command(admin, get(SUMMARY), "")).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.generatedAt").isString())
                .andExpect(jsonPath("$.data.totalTickets").isNumber())
                .andExpect(jsonPath("$.data.byStatus").isArray())
                .andExpect(jsonPath("$.data.byStatus[0].status").value("OPEN"))
                .andExpect(jsonPath("$.data.byStatus[0].count").isNumber())
                .andExpect(jsonPath("$.data.byAssignee").isArray())
                .andExpect(jsonPath("$.data.unassignedCount").isNumber())
                .andReturn().getResponse();
        var summary = mapper.treeToValue(mapper.readTree(response.getContentAsByteArray()).get("data"), TicketAnalyticsDto.class);
        assertThat(summary.byStatus().stream().mapToLong(TicketAnalyticsDto.StatusCount::count).sum())
                .isEqualTo(summary.totalTickets());
        assertThat(summary.byAssignee().stream().mapToLong(TicketAnalyticsDto.AssigneeCount::count).sum()
                + summary.unassignedCount()).isEqualTo(summary.totalTickets());
        return summary;
    }

    @Test
    @Transactional
    void filtersCreationInstantsBeforePagingAndSortsOnlyVisibleTickets() throws Exception {
        String from = "2026-12-11T17:00:00Z";
        String before = "2026-12-12T17:00:00Z";
        entityManager.flush();
        db.update("update tickets set created_at = ?::timestamptz, updated_at = '2026-12-14T00:00Z' where id = ?", from, id);
        var late = datedTicket(customer, "2026-12-12T16:59:59.999999Z");
        datedTicket(customer, "2026-12-11T16:59:59Z");
        datedTicket(customer, before);
        datedTicket(user(UserRole.CUSTOMER), from);
        entityManager.clear();

        for (String order : List.of("CREATED_ASC", "CREATED_DESC", "UPDATED_ASC", "UPDATED_DESC")) {
            boolean firstIsLate = order.equals("CREATED_DESC") || order.equals("UPDATED_ASC");
            mvc.perform(command(customer, get("/api/v1/tickets")
                            .param("createdFrom", from).param("createdBefore", before)
                            .param("status", "OPEN").param("q", "Thiết bị").param("sort", order).param("size", "1"), ""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page.totalElements").value(2))
                    .andExpect(jsonPath("$.data[0].id").value((firstIsLate ? late : id).toString()));
        }
        mvc.perform(command(customer, get("/api/v1/tickets").param("createdFrom", from), ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.data[0].id").value(id.toString()));
        mvc.perform(command(customer, get("/api/v1/tickets").param("createdBefore", before), ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    private UUID datedTicket(ActorPrincipal owner, String createdAt) {
        var ticket = service.createTicket(owner, "Thiết bị hỏng", "TV không có âm thanh.");
        entityManager.flush();
        db.update("update tickets set created_at = ?::timestamptz, updated_at = ?::timestamptz where id = ?",
                createdAt, createdAt, ticket.id());
        return ticket.id();
    }

    @Test
    void rejectsInvalidTicketDatesAndUnsupportedSorts() throws Exception {
        for (var request : List.of(get("/api/v1/tickets").param("sort", "requesterId"),
                get("/api/v1/tickets").param("createdFrom", "invalid"),
                get("/api/v1/tickets").param("createdFrom", "2026-12-13T00:00:00Z")
                        .param("createdBefore", "2026-12-12T00:00:00Z"))) {
            mvc.perform(command(customer, request, ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        }
    }

    private MockHttpServletRequestBuilder upload(ActorPrincipal actor, String name, byte[] content) {
        return multipart("/api/v1/tickets").file(new MockMultipartFile("file", name, "image/png", content))
                .param("subject", "Màn hình hỏng").param("description", "Màn hình bị sọc ngang.")
                .header("X-Actor-Id", actor.userId()).header("X-Actor-Role", actor.role().name());
    }

    @Test
    @Transactional
    void attachmentFollowsCurrentTicketAccessAndDownloadsAsBytes() throws Exception {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        var response = mvc.perform(upload(customer, "../ảnh.png", png))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.attachmentName").value("ảnh.png"))
                .andReturn().getResponse();
        UUID created = UUID.fromString(mapper.readTree(response.getContentAsByteArray()).at("/data/id").asText());
        String detail = "/api/v1/tickets/" + created;
        String download = detail + "/attachment";
        mvc.perform(command(customer, get(detail), "")).andExpect(jsonPath("$.data.attachmentName").value("ảnh.png"));
        for (var viewer : List.of(customer, agent, admin)) {
            mvc.perform(command(viewer, get(download), ""))
                    .andExpect(status().isOk()).andExpect(content().bytes(png))
                    .andExpect(content().contentType("application/octet-stream"))
                    .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment;")))
                    .andExpect(header().string("Cache-Control", "no-store"));
        }
        service.claimTicket(agent, created, 0);
        service.assignTicket(admin, created, otherAgent.userId(), 1);
        mvc.perform(command(otherAgent, get(download), "")).andExpect(status().isOk()).andExpect(content().bytes(png));
        mvc.perform(command(agent, get(download), "")).andExpect(status().isNotFound());
        mvc.perform(command(user(UserRole.CUSTOMER), get(download), "")).andExpect(status().isNotFound());
        mvc.perform(command(customer, get(path("/attachment")), "")).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void acceptsPdfAndJpegAndChecksTheActualImageFormat() throws Exception {
        try (var pdf = new PDDocument(); var output = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(output);
            mvc.perform(upload(customer, "hoa-don.PDF", output.toByteArray())).andExpect(status().isCreated());
        }
        var image = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "jpeg", image);
        mvc.perform(upload(customer, "screen.jpeg", image.toByteArray())).andExpect(status().isCreated());
        mvc.perform(upload(customer, "screen.png", image.toByteArray())).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void invalidAttachmentsDoNotCreateTickets() throws Exception {
        mvc.perform(upload(agent, "image.png", new byte[1])).andExpect(status().isForbidden());
        mvc.perform(upload(customer, "image.png", new byte[0])).andExpect(status().isBadRequest());
        mvc.perform(upload(customer, "image.png", new byte[10 * 1024 * 1024 + 1]))
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.error.code").value("FILE_TOO_LARGE"));
        for (String name : List.of("image.exe", "image.png", "image.pdf", "image.jpg")) {
            mvc.perform(upload(customer, name, "invalid".getBytes())).andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_FILE_TYPE"));
        }
        assertThat(db.queryForObject("select count(*) from tickets where requester_id = ?", Integer.class, customer.userId()))
                .isEqualTo(1);
    }

    @Test
    void openTicketAcceptsCustomerRepliesAndInternalNotesButRejectsStaffPublicReplies() {
        assertThatThrownBy(() -> service.addMessage(admin, id, "Public reply", MessageVisibility.PUBLIC))
                .isInstanceOfSatisfying(AppException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_TICKET_TRANSITION));
        service.addMessage(admin, id, "Internal note", MessageVisibility.INTERNAL);
        service.addMessage(customer, id, "Customer reply", MessageVisibility.PUBLIC);
        assertThat(service.listMessages(admin, id)).hasSize(3);
    }

    @Test
    @Transactional
    void creationClassifiesPriorityAndRecommendsTheLeastLoadedEnabledAgentWithoutClaiming() throws Exception {
        // Keep the test independent of pre-existing agents. These updates roll back with the fixture.
        db.update("update users set enabled = false where role = 'AGENT' and id not in (?, ?)",
                agent.userId(), otherAgent.userId());
        service.claimTicket(agent, id, 0);
        String payload = """
                {"subject":"Bảo hành tủ lạnh","description":"Tủ lạnh bị rò điện, cần kiểm tra."}
                """;
        mvc.perform(command(customer, post("/api/v1/tickets"), payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.version").value(0))
                .andExpect(jsonPath("$.data.assignedAgentId").isEmpty())
                .andExpect(jsonPath("$.data.category").value("Bảo hành"))
                .andExpect(jsonPath("$.data.priority").value("URGENT"))
                .andExpect(jsonPath("$.data.recommendedAgentId").isEmpty())
                .andExpect(jsonPath("$.data.recommendedAgentName").isEmpty());
        var saved = service.listTickets(customer, new TicketListQuery(TicketStatus.OPEN, null, "Bảo hành", null, null, null), 0, 20).data();
        assertThat(saved).singleElement().satisfies(t -> {
            assertThat(t.recommendedAgentId()).isNull();
            assertThat(t.recommendedAgentName()).isNull();
            var detail = service.getTicket(customer, t.id());
            assertThat(detail.recommendedAgentId()).isNull();
            assertThat(detail.recommendedAgentName()).isNull();
            var visible = service.getTicket(admin, t.id());
            assertThat(visible.recommendedAgentId()).isEqualTo(otherAgent.userId());
            assertThat(visible.recommendedAgentName()).isEqualTo("AGENT");
            assertThat(service.getTicket(agent, t.id()).recommendedAgentId()).isNull();
            db.update("update users set enabled = false where id = ?", otherAgent.userId());
            assertThat(service.getTicket(admin, t.id()).recommendedAgentId()).isNull();
            db.update("update users set enabled = true where id = ?", otherAgent.userId());
            service.claimTicket(agent, t.id(), t.version());
            assertThat(service.getTicket(admin, t.id()).recommendedAgentId()).isNull();
        });
        db.update("update users set enabled = false where id in (?, ?)", agent.userId(), otherAgent.userId());
        var noAgent = service.createTicket(customer, "Máy giặt kêu to", "Máy giặt bị rung lắc.");
        assertThat(noAgent.category()).isEqualTo("Máy giặt");
        assertThat(noAgent.priority()).isEqualTo(TicketPriority.NORMAL);
        assertThat(noAgent.status()).isEqualTo(TicketStatus.OPEN);
        var staffView = service.getTicket(admin, noAgent.id());
        assertThat(staffView.recommendedAgentId()).isNull();
        assertThat(staffView.recommendedAgentName()).isNull();
    }

    @Test
    void summaryUsesTheExactContractAndReusesOnlyTheCurrentVersion() throws Exception {
        JsonNode first = summary(agent);
        assertThat(first.size()).isEqualTo(3);
        assertThat(first.path("summary").textValue()).contains("Thiết bị mất tiếng");
        assertThat(first.path("keyPoints").get(0).textValue()).contains("TV không có âm thanh");
        assertThat(first.path("nextAction").isTextual()).isTrue();
        assertThat(db.queryForObject("select ai_summary_version from tickets where id = ?", Long.class, id)).isZero();
        assertThat(mapper.readTree(db.queryForObject("select ai_summary from tickets where id = ?", String.class, id)))
                .isEqualTo(first);
        // A recognizable cached value proves a hit even with a deterministic generator.
        db.update("update tickets set ai_summary = ? where id = ?",
                "{\"summary\":\"cache hit\",\"keyPoints\":[],\"nextAction\":null}", id);
        assertThat(summary(admin).path("summary").textValue()).isEqualTo("cache hit");
        mvc.perform(command(customer, post(path("/ai-summary")), "")).andExpect(status().isForbidden());
        service.claimTicket(agent, id, 0);
        service.addMessage(agent, id, "Nội bộ riêng tư", MessageVisibility.INTERNAL);
        service.addMessage(agent, id, "Đã kiểm tra cổng HDMI.", MessageVisibility.PUBLIC);
        var updated = summary(agent);
        assertThat(updated.toString()).contains("HDMI").doesNotContain("Nội bộ riêng tư", "cache hit");
        assertThat(db.queryForObject("select ai_summary_version from tickets where id = ?", Long.class, id)).isEqualTo(3);
        mvc.perform(command(otherAgent, post(path("/ai-summary")), "")).andExpect(status().isNotFound());
        service.transitionTicket(agent, id, TicketAction.RESOLVE, 3);
        assertThat(summary(admin).get("nextAction").isNull()).isTrue();
        service.transitionTicket(customer, id, TicketAction.CLOSE, 4);
        assertThat(summary(admin).path("summary").textValue()).contains("đã đóng");
        assertThat(service.getTicket(admin, id).version()).isEqualTo(5);
    }

    private JsonNode summary(ActorPrincipal actor) throws Exception {
        byte[] body = mvc.perform(command(actor, post(path("/ai-summary")), "")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        return mapper.readTree(body).get("data");
    }

    @Test
    void lateClaimNeedsAReceiptForTheSameAgentTicketAndVersionToReportConflict() throws Exception {
        var firstView = service.getTicket(agent, id);
        var secondView = service.getTicket(otherAgent, id);
        assertThat(secondView.claimReceipt()).isNotBlank().isNotEqualTo(firstView.claimReceipt());
        assertThat(service.getTicket(customer, id).claimReceipt()).isNull();
        assertThat(service.getTicket(admin, id).claimReceipt()).isNull();
        assertThat(service.claimTicket(agent, id, firstView.version(), firstView.claimReceipt()).claimReceipt()).isNull();

        String payload = "{\"version\":%d,\"claimReceipt\":\"%s\"}";
        mvc.perform(command(otherAgent, post(path("/claim")), payload.formatted(secondView.version(), secondView.claimReceipt())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("TICKET_ALREADY_CLAIMED"));
        for (String wrongReceipt : List.of(payload.formatted(0, firstView.claimReceipt()), payload.formatted(1, secondView.claimReceipt()))) {
            mvc.perform(command(otherAgent, post(path("/claim")), wrongReceipt))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
        }
        mvc.perform(command(otherAgent, get(path("")), "")).andExpect(status().isNotFound());
        mvc.perform(command(otherAgent, post("/api/v1/tickets/{id}/claim", UUID.randomUUID()),
                        payload.formatted(0, secondView.claimReceipt())))
                .andExpect(status().isNotFound());
        assertThat(service.getTicket(admin, id).version()).isEqualTo(1);
        assertThat(service.listEvents(admin, id)).extracting(TicketEventDto::eventType)
                .containsExactly(TicketEventType.TICKET_CREATED, TicketEventType.CLAIMED);
    }

    @Test
    void claimReturnsTheSameNotFoundForMissingAndOtherAgentsTickets() throws Exception {
        service.assignTicket(admin, id, otherAgent.userId(), 0);
        for (UUID target : List.of(UUID.randomUUID(), id)) {
            mvc.perform(command(agent, post("/api/v1/tickets/{id}/claim", target), "{\"version\":0}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"))
                    .andExpect(jsonPath("$.error.message").value("Không tìm thấy phiếu."));
        }
        assertThat(service.getTicket(admin, id).assignedAgentId()).isEqualTo(otherAgent.userId());
        assertThat(service.listEvents(admin, id)).extracting(TicketEventDto::eventType)
                .doesNotContain(TicketEventType.CLAIMED);
    }

    @Test
    @Transactional
    void onlyOneAgentClaimsAndOnlyOneEventCommits() throws Exception {
        // Commit the OPEN fixture so both connections can see it.
        TestTransaction.flagForCommit();
        TestTransaction.end();
        TestTransaction.start();
        try (var worker = Executors.newSingleThreadExecutor()) {
            Future<?> contender;
            try {
                mvc.perform(command(agent, post(path("/claim")), "{\"version\":0}")).andExpect(status().isOk());
                int winnerPid = db.queryForObject("select pg_backend_pid()", Integer.class);
                contender = worker.submit(() -> mvc.perform(command(otherAgent, post(path("/claim")), "{\"version\":0}"))
                        .andExpect(status().isConflict())
                        .andExpect(jsonPath("$.error.code").value("TICKET_VERSION_CONFLICT")));
                // Hold the winning transaction open until the contender has seen OPEN and is waiting to update.
                await().atMost(Duration.ofSeconds(5)).until(() -> db.queryForObject("""
                        select exists(select 1 from pg_stat_activity where ? = any(pg_blocking_pids(pid)))
                        """, Boolean.class, winnerPid));
                TestTransaction.flagForCommit();
            } finally {
                TestTransaction.end();
            }
            contender.get(5, TimeUnit.SECONDS);
        }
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
        var mine = new TicketListQuery(null, "me", null, null, null, null);
        assertThat(service.listTickets(agent, mine, 0, 20).data()).singleElement().satisfies(t -> {
            assertThat(t.requesterName()).isEqualTo("CUSTOMER");
            assertThat(t.assignedAgentName()).isEqualTo("AGENT");
        });
    }

    @Test
    void priorityChangesAreVersionedAndAuditedIndependentlyOfStatus() throws Exception {
        mvc.perform(priority(admin, "HIGH", 0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.version").value(1));
        var claimed = service.claimTicket(agent, id, 1);
        mvc.perform(priority(agent, "HIGH", claimed.version())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(claimed.version()));
        assertThat(service.getTicket(agent, id).updatedAt()).isEqualTo(claimed.updatedAt());
        mvc.perform(priority(agent, "LOW", claimed.version())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.assignedAgentId").value(agent.userId().toString()))
                .andExpect(jsonPath("$.data.version").value(3));
        mvc.perform(priority(admin, "NORMAL", claimed.version())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("TICKET_VERSION_CONFLICT"));
        var waiting = service.transitionTicket(agent, id, TicketAction.WAIT_CUSTOMER, 3, "Mẫu TV nào?");
        mvc.perform(priority(agent, "NORMAL", waiting.version())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("WAITING_CUSTOMER"))
                .andExpect(jsonPath("$.data.priority").value("NORMAL"));
        assertThat(service.listEvents(admin, id)).filteredOn(e -> e.eventType() == TicketEventType.PRIORITY_CHANGED)
                .hasSize(3).element(1).satisfies(event -> {
                    assertThat(event.actorId()).isEqualTo(agent.userId());
                    assertThat(event.oldValue()).containsExactly(entry("priority", "HIGH"));
                    assertThat(event.newValue()).containsExactly(entry("priority", "LOW"));
                });
        assertThat(service.customerStatusChanges(customer, id)).hasSize(2);
    }

    @Test
    void priorityRequiresCurrentStaffAccessAndAnActiveTicket() throws Exception {
        mvc.perform(priority(customer, "HIGH", 0)).andExpect(status().isForbidden());
        mvc.perform(priority(agent, "HIGH", 0)).andExpect(status().isForbidden());
        for (String value : List.of("URGENT", "UNKNOWN")) {
            mvc.perform(priority(admin, value, 0)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        }
        mvc.perform(command(admin, patch(path("/priority")), "{\"priority\":\"HIGH\"}")).andExpect(status().isBadRequest());
        service.claimTicket(agent, id, 0);
        service.assignTicket(admin, id, otherAgent.userId(), 1);
        mvc.perform(priority(agent, "HIGH", 1)).andExpect(status().isNotFound());
        var resolved = service.transitionTicket(otherAgent, id, TicketAction.RESOLVE, 2);
        mvc.perform(priority(otherAgent, "LOW", resolved.version())).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INVALID_TICKET_TRANSITION"));
        var closed = service.transitionTicket(customer, id, TicketAction.CLOSE, resolved.version());
        mvc.perform(priority(admin, "LOW", closed.version())).andExpect(status().isConflict());
        assertThat(service.getTicket(admin, id).priority()).isEqualTo(TicketPriority.NORMAL);
        assertThat(service.listEvents(admin, id)).noneMatch(e -> e.eventType() == TicketEventType.PRIORITY_CHANGED);
    }

    @Test
    void concurrentPriorityUpdatesHaveOneWinnerAndOneEvent() throws Exception {
        service.claimTicket(agent, id, 0);
        race(priority(agent, "LOW", 1), priority(admin, "HIGH", 1));
        var current = service.getTicket(admin, id);
        assertThat(current.version()).isEqualTo(2);
        assertThat(service.listEvents(admin, id)).filteredOn(e -> e.eventType() == TicketEventType.PRIORITY_CHANGED)
                .singleElement().satisfies(e -> assertThat(e.newValue().get("priority")).isEqualTo(current.priority().name()));
    }

    private MockHttpServletRequestBuilder priority(ActorPrincipal actor, String priority, long version) {
        return command(actor, patch(path("/priority")), "{\"priority\":\"%s\",\"version\":%d}".formatted(priority, version));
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
        var byNumber = new TicketListQuery(null, null, service.getTicket(admin, id).ticketNumber(), null, null, null);
        assertThat(service.listTickets(agent, byNumber, 0, 20).data()).isEmpty();
        var stranger = user(UserRole.CUSTOMER);
        assertThatThrownBy(() -> service.getTicket(stranger, id)).isInstanceOf(AppException.class);
        assertThat(service.listTickets(stranger, new TicketListQuery(null, null, null, null, null, null), 0, 20).data()).isEmpty();
    }

    @Test
    void cursorPaginationWalksPagesDeterministicallyAndRejectsInvalidCursors() throws Exception {
        List<UUID> extraIds = new ArrayList<>();
        try {
            extraIds.add(service.createTicket(customer, "Phiếu bổ sung 1", "Chi tiết lỗi thứ nhất.").id());
            extraIds.add(service.createTicket(customer, "Phiếu bổ sung 2", "Chi tiết lỗi thứ hai.").id());
            var hiddenForAgent = service.createTicket(customer, "Phiếu gán nhân viên khác", "Chi tiết lỗi thứ ba.").id();
            extraIds.add(hiddenForAgent);
            service.assignTicket(admin, hiddenForAgent, otherAgent.userId(), 0);

            String page1Body = mvc.perform(command(customer, get("/api/v1/tickets/cursor?size=2&sort=CREATED_ASC"), ""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.page.hasNext").value(true))
                    .andExpect(jsonPath("$.page.totalElements").value(4))
                    .andReturn().getResponse().getContentAsString();
            JsonNode p1 = mapper.readTree(page1Body);
            String cursor = p1.path("page").path("nextCursor").asText();
            assertThat(cursor).isNotBlank();

            String page2Body = mvc.perform(command(customer,
                            get("/api/v1/tickets/cursor").param("size", "2").param("sort", "CREATED_ASC").param("cursor", cursor), ""))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.page.hasNext").value(false))
                    .andExpect(jsonPath("$.page.nextCursor").isEmpty())
                    .andExpect(jsonPath("$.page.totalElements").isEmpty())
                    .andReturn().getResponse().getContentAsString();
            JsonNode p2 = mapper.readTree(page2Body);

            Set<UUID> seen = new HashSet<>();
            p1.path("data").forEach(row -> seen.add(UUID.fromString(row.path("id").asText())));
            p2.path("data").forEach(row -> seen.add(UUID.fromString(row.path("id").asText())));
            assertThat(seen).containsExactlyInAnyOrder(id, extraIds.get(0), extraIds.get(1), extraIds.get(2));

            mvc.perform(command(customer,
                            get("/api/v1/tickets/cursor").param("sort", "UPDATED_DESC").param("cursor", cursor), ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
            mvc.perform(command(customer,
                            get("/api/v1/tickets/cursor").param("cursor", "tampered!cursor"), ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

            String agentBody = mvc.perform(command(agent, get("/api/v1/tickets/cursor?size=10"), ""))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            Set<UUID> agentSeen = new HashSet<>();
            mapper.readTree(agentBody).path("data").forEach(row -> agentSeen.add(UUID.fromString(row.path("id").asText())));
            assertThat(agentSeen).contains(id, extraIds.get(0), extraIds.get(1)).doesNotContain(hiddenForAgent);
        } finally {
            for (UUID ticketId : extraIds) {
                db.update("delete from ticket_events where ticket_id = ?", ticketId);
                db.update("delete from ticket_messages where ticket_id = ?", ticketId);
                db.update("delete from tickets where id = ?", ticketId);
            }
        }
    }
}
