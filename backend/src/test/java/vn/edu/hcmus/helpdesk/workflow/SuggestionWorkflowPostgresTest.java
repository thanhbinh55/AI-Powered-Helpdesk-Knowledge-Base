package vn.edu.hcmus.helpdesk.workflow;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort;
import vn.edu.hcmus.helpdesk.ai.infrastructure.LLMChatProviderPort.Draft;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.application.UserApplicationService;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.knowledge.application.KnowledgeApplicationService;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;
import vn.edu.hcmus.helpdesk.workflow.application.ApplySuggestionWorkflowService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "app.security.allow-dev-actor-headers=true")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class SuggestionWorkflowPostgresTest {
    @PersistenceContext EntityManager em;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate transactions;
    @Autowired ApplySuggestionWorkflowService workflow;
    @Autowired UserApplicationService users;
    @Autowired UserRepository userRepository;
    @Autowired JwtTokenProvider tokens;
    @SpyBean KnowledgeApplicationService knowledge;
    @MockBean LLMChatProviderPort llm;
    final UUID document = UUID.randomUUID(), chunk = UUID.randomUUID();
    static final String EXCERPT = "Chính sách bảo hành trong 24 tháng.";
    final UUID ticket = UUID.randomUUID(), otherTicket = UUID.randomUUID(), suggestion = UUID.randomUUID();
    final UUID agent = UUID.randomUUID(), customer = UUID.randomUUID(), replacement = UUID.randomUUID();
    final UUID admin = UUID.randomUUID();

    @BeforeEach
    void seed() {
        user(agent, "AGENT");
        user(replacement, "AGENT");
        user(customer, "CUSTOMER");
        for (UUID id : List.of(ticket, otherTicket)) {
            db.update("""
                    insert into tickets (id,ticket_number,requester_id,assigned_agent_id,subject,status)
                    values (?,?,?,?, 'Test workflow', 'IN_PROGRESS')
                    """, id, "WF-" + id.toString().substring(0, 16), customer, agent);
        }
        db.update("""
                insert into ai_suggestions (id,ticket_id,requested_by,status,suggested_text,prompt_version,ticket_version)
                values (?,?,?,'GENERATED','Original draft','test',0)
                """, suggestion, ticket, agent);
        db.update("""
                insert into knowledge_documents(id,title,original_filename,storage_key,mime_type,size_bytes,content_hash,status,published,uploaded_by)
                values (?, 'Policy', 'policy.md', ?, 'text/markdown', 10, 'hash', 'READY', true, ?)
                """, document, document.toString(), agent);
        db.update("""
                insert into knowledge_chunks(id,document_id,chunk_index,content,embedding)
                values (?,?,0,'Policy',array_fill(0.1::real, ARRAY[768])::vector)
                """, chunk, document);
        db.update("insert into ai_suggestion_sources(id,suggestion_id,chunk_id,citation_order,document_title_snapshot,excerpt_snapshot) values (?,?,?,1,'Policy','Policy')",
                UUID.randomUUID(), suggestion, chunk);
    }

    private void user(UUID id, String role) {
        db.update("insert into users(id,email,full_name,role,password_hash) values(?,?,?,?,?)",
                id, id + "@example.test", role, role, "fixture");
    }

    @AfterEach
    void cleanup() {
        db.update("delete from ticket_messages where ticket_id in (?,?)", ticket, otherTicket);
        db.update("delete from ai_suggestion_sources where suggestion_id in (select id from ai_suggestions where ticket_id = ?)", ticket);
        db.update("delete from ai_suggestions where ticket_id = ?", ticket);
        db.update("delete from knowledge_chunks where id = ?", chunk);
        db.update("delete from knowledge_documents where id = ?", document);
        db.update("delete from tickets where id in (?,?)", ticket, otherTicket);
        db.update("delete from users where id in (?,?,?,?)", agent, customer, replacement, admin);
    }

    private MockHttpServletRequestBuilder apply(UUID id) {
        return apply(id, suggestion);
    }

    private MockHttpServletRequestBuilder apply(UUID id, UUID suggestionId) {
        return post("/api/v1/tickets/{id}/messages", id).contentType("application/json").content("""
                {"visibility":"PUBLIC","body":"Edited reply","suggestionId":"%s"}
                """.formatted(suggestionId));
    }

    private MockHttpServletRequestBuilder discard() {
        return post("/api/v1/ai-suggestions/{id}/discard", suggestion);
    }

    private MockHttpServletRequestBuilder asAgent(MockHttpServletRequestBuilder request) {
        return request.header("X-Actor-Id", agent).header("X-Actor-Role", "AGENT");
    }

    private String storedStatus() {
        return db.queryForObject("select status from ai_suggestions where id = ?", String.class, suggestion);
    }

    private void assertMessages(int count) {
        var messages = db.queryForList("""
                select body from ticket_messages where ticket_id = ? and source_suggestion_id = ? and visibility = 'PUBLIC'
                """, String.class, ticket, suggestion);
        assertThat(messages).hasSize(count).allMatch("Edited reply"::equals);
        assertThat(db.queryForObject("select count(*) from ticket_messages where ticket_id = ?", Integer.class, ticket))
                .isEqualTo(count);
    }

    private void stubEvidence() {
        doReturn(List.of(new RetrievedChunk(chunk, document, "Bảo hành", 0, null, EXCERPT, 0.93)))
                .when(knowledge).search(anyString(), any(), anyInt(), anyDouble());
    }

    @Test
    void agentDisabledDuringGenerationReceivesNoDraftOrSources() throws Exception {
        stubEvidence();
        when(llm.generateDraft(any(), any())).thenAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            try (var pool = Executors.newSingleThreadExecutor()) {
                pool.submit(() -> users.setAgentEnabled(agent, false)).get(5, TimeUnit.SECONDS);
            }
            return new Draft("Có bảo hành [1].", List.of(chunk.toString()), "mock");
        });
        String token = tokens.generateAccessToken(userRepository.findById(agent).orElseThrow(), Instant.now());

        mvc.perform(post("/api/v1/tickets/{id}/ai-suggestions", ticket).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_DISABLED"))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(content().string(not(containsString(EXCERPT))));
        assertThat(db.queryForList("select id from ai_suggestions where ticket_id = ?", UUID.class, ticket))
                .containsExactly(suggestion);
    }

    private UUID generate() throws Exception {
        stubEvidence();
        when(llm.generateDraft(any(), any())).thenReturn(new Draft("Có bảo hành [1].", List.of(chunk.toString()), "mock"));
        var generated = mvc.perform(asAgent(post("/api/v1/tickets/{id}/ai-suggestions", ticket)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.promptVersion").value(LLMChatProviderPort.PROMPT_VERSION));
        return UUID.fromString(JsonPath.read(
                generated.andReturn().getResponse().getContentAsString(), "$.data.id"));
    }

    @Test
    void adminCannotSendSuggestionOnAnOpenTicket() throws Exception {
        user(admin, "ADMIN");
        db.update("update tickets set status='OPEN', assigned_agent_id=null where id=?", ticket);
        mvc.perform(apply(ticket).header("X-Actor-Id", admin).header("X-Actor-Role", "ADMIN"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INVALID_TICKET_TRANSITION"));
        assertMessages(0);
        assertThat(storedStatus()).isEqualTo("GENERATED");
    }

    @Test
    void customerReplyMakesGeneratedSuggestionStale() throws Exception {
        UUID generatedId = generate();

        mvc.perform(post("/api/v1/tickets/{id}/messages", ticket)
                        .header("X-Actor-Id", customer).header("X-Actor-Role", "CUSTOMER")
                        .contentType("application/json").content("""
                                {"visibility":"PUBLIC","body":"Khách hàng bổ sung thông tin"}
                                """))
                .andExpect(status().isCreated());
        assertThat(db.queryForObject("""
                select t.updated_at > s.created_at from tickets t
                join ai_suggestions s on s.ticket_id = t.id where s.id = ?
                """, Boolean.class, generatedId)).isTrue();

        mvc.perform(asAgent(apply(ticket, generatedId))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("TICKET_VERSION_CONFLICT"));
        assertThat(db.queryForList("select author_id from ticket_messages where ticket_id = ?", UUID.class, ticket))
                .containsExactly(customer);
        assertThat(db.queryForObject("select status from ai_suggestions where id = ?", String.class, generatedId))
                .isEqualTo("GENERATED");
    }

    @Test
    void freshSuggestionKeepsPlainPromptVersionAndCanBeSent() throws Exception {
        UUID generatedId = generate();
        assertThat(db.queryForObject("select prompt_version from ai_suggestions where id = ?", String.class, generatedId))
                .isEqualTo(LLMChatProviderPort.PROMPT_VERSION);

        mvc.perform(asAgent(apply(ticket, generatedId))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sourceSuggestionId").value(generatedId.toString()));
        assertThat(db.queryForObject("select status from ai_suggestions where id = ?", String.class, generatedId))
                .isEqualTo("APPLIED");
    }

    @Test
    void rejectsChangedVersionWithdrawnSourceAndDisabledStaffBeforeApplying() throws Exception {
        db.update("update tickets set version=1 where id=?", ticket);
        mvc.perform(asAgent(apply(ticket))).andExpect(status().isConflict());
        db.update("update tickets set version=0 where id=?", ticket);
        db.update("update knowledge_documents set published=false where id=?", document);
        mvc.perform(asAgent(apply(ticket))).andExpect(status().isConflict());
        db.update("update users set enabled=false where id=?", agent);
        mvc.perform(asAgent(apply(ticket))).andExpect(status().isForbidden());
        assertMessages(0);
        assertThat(storedStatus()).isEqualTo("GENERATED");
    }

    @Test
    void discardReturnsUpdatedSuggestionWithoutSendingAMessage() throws Exception {
        mvc.perform(asAgent(discard())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(suggestion.toString()))
                .andExpect(jsonPath("$.data.status").value("DISCARDED"));
        assertThat(storedStatus()).isEqualTo("DISCARDED");
        mvc.perform(asAgent(apply(ticket))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SUGGESTION_NOT_APPLICABLE"));
        assertMessages(0);
    }

    @Test
    void twoAppliesCreateOneLinkedPublicReply() throws Exception {
        assertThat(race(apply(ticket), apply(ticket))).containsExactlyInAnyOrder(201, 409);
        assertThat(storedStatus()).isEqualTo("APPLIED");
        assertThat(db.queryForObject("select applied_at is not null from ai_suggestions where id = ?", Boolean.class, suggestion)).isTrue();
        assertMessages(1);
    }

    @Test
    void applyAndDiscardCommitOneConsistentOutcome() throws Exception {
        var results = race(apply(ticket), discard());
        if (results.getFirst() == 201) {
            assertThat(results).containsExactly(201, 409);
            assertThat(storedStatus()).isEqualTo("APPLIED");
            assertMessages(1);
        } else {
            assertThat(results).containsExactly(409, 200);
            assertThat(storedStatus()).isEqualTo("DISCARDED");
            assertMessages(0);
        }
    }

    private List<Integer> race(MockHttpServletRequestBuilder first, MockHttpServletRequestBuilder second) throws Exception {
        var gate = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> compete(gate, first));
            var b = pool.submit(() -> compete(gate, second));
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        }
    }

    private int compete(CyclicBarrier gate, MockHttpServletRequestBuilder request) throws Exception {
        gate.await(5, TimeUnit.SECONDS);
        var result = mvc.perform(asAgent(request));
        int code = result.andReturn().getResponse().getStatus();
        if (code == 409) result.andExpect(jsonPath("$.error.code").value("SUGGESTION_NOT_APPLICABLE"));
        return code;
    }

    @Test
    void rollbackUndoesBothMessageAndAppliedStatus() {
        var actor = new ActorPrincipal(agent, "", UserRole.AGENT, true);
        transactions.executeWithoutResult(tx -> {
            workflow.sendPublicReplyFromSuggestion(actor, ticket, suggestion, "Edited reply");
            // Flush both writes so the assertions exercise PostgreSQL rollback.
            em.flush();
            assertThat(storedStatus()).isEqualTo("APPLIED");
            assertMessages(1);
            tx.setRollbackOnly();
        });
        assertThat(storedStatus()).isEqualTo("GENERATED");
        assertMessages(0);
    }

    @Test
    void rejectsCrossTicketAndRechecksOwnershipOnHistoryAndBothCommands() throws Exception {
        mvc.perform(asAgent(apply(otherTicket))).andExpect(status().isNotFound());
        mvc.perform(asAgent(get("/api/v1/tickets/{id}/ai-suggestions", ticket))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(suggestion.toString()));
        db.update("update tickets set assigned_agent_id = ?, version = version + 1 where id = ?", replacement, ticket);
        mvc.perform(asAgent(get("/api/v1/tickets/{id}/ai-suggestions", ticket))).andExpect(status().isNotFound());
        mvc.perform(asAgent(apply(ticket))).andExpect(status().isNotFound());
        mvc.perform(asAgent(discard())).andExpect(status().isNotFound());
        assertThat(storedStatus()).isEqualTo("GENERATED");
        assertMessages(0);
    }

    @Test
    void resolvedAndClosedTicketsRejectBothCommands() throws Exception {
        for (String state : List.of("RESOLVED", "CLOSED")) {
            db.update("update tickets set status = ? where id = ?", state, ticket);
            mvc.perform(asAgent(apply(ticket))).andExpect(status().isConflict());
            mvc.perform(asAgent(discard())).andExpect(status().isConflict());
        }
        assertThat(storedStatus()).isEqualTo("GENERATED");
        assertMessages(0);
    }
}
