package vn.edu.hcmus.helpdesk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionWorker;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-End integration test across Identity, Ticket, Knowledge, AI Copilot, and Workflow (SCRUM-40).
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
@TestPropertySource(properties = {
        "app.ai.mode=mock",
        "app.ai.min-similarity=0.0",
        "app.knowledge.ingestion.poll-delay-ms=3600000"
})
class FullSystemE2EPostgresTest {

    @org.springframework.boot.test.mock.mockito.MockBean
    vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityMail identityMail;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper objectMapper;
    @Autowired KnowledgeIngestionWorker ingestionWorker;

    private final List<String> createdEmails = new ArrayList<>();
    private final List<UUID> createdTicketIds = new ArrayList<>();
    private final List<UUID> createdDocumentIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (UUID ticketId : createdTicketIds) {
            db.update("delete from ticket_messages where ticket_id = ?", ticketId);
            db.update("delete from ai_suggestion_sources where suggestion_id in (select id from ai_suggestions where ticket_id = ?)", ticketId);
            db.update("delete from ai_suggestions where ticket_id = ?", ticketId);
            db.update("delete from ticket_events where ticket_id = ?", ticketId);
            db.update("delete from tickets where id = ?", ticketId);
        }
        for (UUID docId : createdDocumentIds) {
            db.update("delete from knowledge_chunks where document_id = ?", docId);
            db.update("delete from knowledge_ingestion_jobs where document_id = ?", docId);
            db.update("delete from knowledge_documents where id = ?", docId);
        }
        for (String email : createdEmails) {
            db.update("delete from auth_sessions where user_id in (select id from users where email = ?)", email);
            db.update("delete from users where email = ?", email);
        }
        createdTicketIds.clear();
        createdDocumentIds.clear();
        createdEmails.clear();
    }

    @Test
    void fullElectronicsHelpdeskEndToEndFlow() throws Exception {
        // 1. Customer registers and logs in
        String customerEmail = uniqueEmail("e2e-cust");
        String customerPass = randomPass();
        createdEmails.add(customerEmail);
        org.mockito.Mockito.when(identityMail.configured()).thenReturn(true);
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("fullName", "Khach Hang E2E", "email", customerEmail))))
                .andExpect(status().isAccepted());
        var token = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(identityMail).verification(org.mockito.Mockito.eq(customerEmail), token.capture());
        mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "token", token.getValue(), "password", customerPass, "confirmPassword", customerPass))))
                .andExpect(status().isNoContent());
        String customerToken = login(customerEmail, customerPass);

        // 2. Customer creates an electronics warranty ticket
        MvcResult ticketRes = mvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subject":"TV Samsung không lên nguồn","description":"TV Samsung 55 inch không lên nguồn dù đã cắm điện, còn bảo hành không?"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();
        UUID ticketId = UUID.fromString(json(ticketRes).path("data").path("id").asText());
        createdTicketIds.add(ticketId);
        long version = json(ticketRes).path("data").path("version").asLong();

        // 3. Admin creates Agent; Agent views queue and claims ticket
        String adminPass = randomPass();
        String adminEmail = createDirectAdmin(uniqueEmail("e2e-admin"), adminPass);
        String adminToken = login(adminEmail, adminPass);

        String agentEmail = uniqueEmail("e2e-agent");
        String agentPass = randomPass();
        createdEmails.add(agentEmail);
        mvc.perform(post("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Nhan Vien E2E","email":"%s","password":"%s"}
                                """.formatted(agentEmail, agentPass)))
                .andExpect(status().isCreated());
        String agentToken = login(agentEmail, agentPass);

        mvc.perform(get("/api/v1/tickets")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk());

        MvcResult claimedRes = mvc.perform(post("/api/v1/tickets/{id}/claim", ticketId)
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andReturn();
        version = json(claimedRes).path("data").path("version").asLong();

        // 4. Admin uploads & publishes Electronics Warranty Policy
        String policyContent = "TV Samsung không lên nguồn\n"
                + "TV Samsung 55 inch không lên nguồn dù đã cắm điện, còn bảo hành không?";
        MockMultipartFile policyFile = new MockMultipartFile(
                "file", "bao-hanh-tv-e2e.md", "text/markdown", policyContent.getBytes(StandardCharsets.UTF_8));
        MvcResult uploadRes = mvc.perform(multipart("/api/v1/knowledge/documents")
                        .file(policyFile)
                        .param("title", "Chính sách bảo hành TV Samsung E2E")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted())
                .andReturn();
        UUID docId = UUID.fromString(json(uploadRes).path("data").path("id").asText());
        createdDocumentIds.add(docId);

        ingestionWorker.pollAndProcessNextJob();

        mvc.perform(post("/api/v1/knowledge/documents/{id}/publish", docId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.published").value(true));

        // 5. Agent generates AI Copilot suggestion & checks citation
        MvcResult aiRes = mvc.perform(post("/api/v1/tickets/{id}/ai-suggestions", ticketId)
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("GENERATED"))
                .andExpect(jsonPath("$.data.citations").isNotEmpty())
                .andReturn();
        JsonNode aiData = json(aiRes).path("data");
        UUID suggestionId = UUID.fromString(aiData.path("id").asText());
        String draftText = aiData.path("suggestedText").asText();
        assertThat(draftText).contains("[1]");

        // 6. Agent sends PUBLIC reply using the AI suggestion
        mvc.perform(post("/api/v1/tickets/{id}/messages", ticketId)
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":%s,"visibility":"PUBLIC","suggestionId":"%s"}
                                """.formatted(objectMapper.writeValueAsString(draftText), suggestionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.visibility").value("PUBLIC"));

        // 7. Agent marks ticket RESOLVED (refresh version after PUBLIC reply)
        MvcResult refreshed = mvc.perform(get("/api/v1/tickets/{id}", ticketId)
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn();
        version = json(refreshed).path("data").path("version").asLong();

        MvcResult resolvedRes = mvc.perform(post("/api/v1/tickets/{id}/transitions", ticketId)
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RESOLVE\",\"version\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andReturn();
        version = json(resolvedRes).path("data").path("version").asLong();

        // 8. Customer confirms CLOSED
        mvc.perform(post("/api/v1/tickets/{id}/transitions", ticketId)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"CLOSE\",\"version\":" + version + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    private String uniqueEmail(String prefix) {
        return prefix.toLowerCase() + "-" + UUID.randomUUID() + "@example.test";
    }

    private String randomPass() {
        return "E2e-" + UUID.randomUUID();
    }

    private String createDirectAdmin(String email, String password) {
        String bcrypt = new BCryptPasswordEncoder(10).encode(password);
        db.update(
                "insert into users (id, email, password_hash, full_name, role, enabled) values (?, ?, ?, ?, 'ADMIN', true)",
                UUID.randomUUID(), email, bcrypt, "Admin E2E");
        return email;
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return json(res).path("data").path("accessToken").asText();
    }

    private JsonNode json(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }
}
