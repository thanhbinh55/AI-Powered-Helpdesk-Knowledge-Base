package vn.edu.hcmus.helpdesk.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.hcmus.helpdesk.identity.api.AuthController;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end HTTP + PostgreSQL integration tests for Identity, JWT, and RBAC (SCRUM-45: TC-ID-01..06).
 */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class IdentityPostgresTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper objectMapper;

    private final List<String> createdEmails = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (String email : createdEmails) {
            db.update("delete from auth_sessions where user_id in (select id from users where email = ?)", email);
            db.update("delete from users where email = ?", email);
        }
        createdEmails.clear();
    }

    @Test
    void tcId01_registerForcesCustomerRoleNormalizesEmailAndBlocksDuplicate() throws Exception {
        String rawEmail = uniqueEmail("TC01").toUpperCase();
        String normalized = rawEmail.toLowerCase();
        createdEmails.add(normalized);

        String bodyWithSpoofedRole = """
                {
                  "fullName": "Nguyen Van A",
                  "email": "%s",
                  "password": "Password@123",
                  "confirmPassword": "Password@123",
                  "role": "ADMIN"
                }
                """.formatted(rawEmail);

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyWithSpoofedRole))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value(normalized))
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"));

        String storedRole = db.queryForObject(
                "select role from users where email = ?", String.class, normalized);
        assertThat(storedRole).isEqualTo("CUSTOMER");

        String duplicateUpper = """
                {
                  "fullName": "Duplicate User",
                  "email": "%s",
                  "password": "Password@123",
                  "confirmPassword": "Password@123"
                }
                """.formatted(normalized.toUpperCase());

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateUpper))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void tcId02_loginVerifiesBcryptHashAndHidesEmailExistence() throws Exception {
        String email = registerCustomer(uniqueEmail("tc02"), "Secret@123");

        String hash = db.queryForObject(
                "select password_hash from users where email = ?", String.class, email);
        assertThat(hash).startsWith("$2");

        MvcResult wrongPassword = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Wrong@999"}
                                """.formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"))
                .andReturn();

        MvcResult unknownEmail = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody-%s@example.test","password":"Wrong@999"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"))
                .andReturn();

        String msg1 = objectMapper.readTree(wrongPassword.getResponse().getContentAsString())
                .path("error").path("message").asText();
        String msg2 = objectMapper.readTree(unknownEmail.getResponse().getContentAsString())
                .path("error").path("message").asText();
        assertThat(msg1).isEqualTo(msg2);
    }

    @Test
    void tcId03_refreshTokenRotationIssuesNewCookieAndBlocksOldTokenReuse() throws Exception {
        String email = registerCustomer(uniqueEmail("tc03"), "Secret@123");
        LoginSession session = login(email, "Secret@123");
        assertThat(session.refreshCookie()).isNotNull();

        MvcResult rotated = mvc.perform(post("/api/v1/auth/refresh")
                        .cookie(session.refreshCookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        Cookie newCookie = rotated.getResponse().getCookie(AuthController.REFRESH_COOKIE_NAME);
        assertThat(newCookie).isNotNull();
        assertThat(newCookie.getValue()).isNotBlank().isNotEqualTo(session.refreshCookie().getValue());

        mvc.perform(post("/api/v1/auth/refresh")
                        .cookie(session.refreshCookie()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REVOKED"));
    }

    @Test
    void tcId04_disablingAgentRevokesSessionsAndBlocksExistingJwtImmediately() throws Exception {
        String adminEmail = createDirectUser(uniqueEmail("admin04"), "Admin@123", "ADMIN");
        String adminToken = login(adminEmail, "Admin@123").accessToken();

        String agentEmail = uniqueEmail("agent04");
        createdEmails.add(agentEmail);
        MvcResult createdAgent = mvc.perform(post("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Support Agent","email":"%s","password":"Agent@123"}
                                """.formatted(agentEmail)))
                .andExpect(status().isCreated())
                .andReturn();
        String agentId = objectMapper.readTree(createdAgent.getResponse().getContentAsString())
                .path("data").path("id").asText();

        LoginSession agentSession = login(agentEmail, "Agent@123");

        mvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + agentSession.accessToken()))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/v1/admin/agents/{id}/enabled", agentId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));

        mvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + agentSession.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_DISABLED"));

        Integer activeSessions = db.queryForObject(
                "select count(*) from auth_sessions where user_id = ?::uuid and revoked_at is null",
                Integer.class, agentId);
        assertThat(activeSessions).isZero();
    }

    @Test
    void tcId05_rbacBlocksCustomerAndAgentFromAdminAgentsEndpoint() throws Exception {
        String customerEmail = registerCustomer(uniqueEmail("cust05"), "Secret@123");
        String agentEmail = createDirectUser(uniqueEmail("agent05"), "Secret@123", "AGENT");
        String adminEmail = createDirectUser(uniqueEmail("admin05"), "Secret@123", "ADMIN");

        String customerToken = login(customerEmail, "Secret@123").accessToken();
        String agentToken = login(agentEmail, "Secret@123").accessToken();
        String adminToken = login(adminEmail, "Secret@123").accessToken();

        mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void tcId06_profileUpdateAndChangePasswordValidation() throws Exception {
        String email = registerCustomer(uniqueEmail("tc06"), "Secret@123");
        String token = login(email, "Secret@123").accessToken();

        mvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated Name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Updated Name"));

        mvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Wrong@123","newPassword":"NewPass@123","confirmPassword":"NewPass@123"}
                                """))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Secret@123","newPassword":"NewPass@123","confirmPassword":"NewPass@123"}
                                """))
                .andExpect(status().isNoContent());

        login(email, "NewPass@123");
    }

    private String uniqueEmail(String prefix) {
        return prefix.toLowerCase() + "-" + UUID.randomUUID() + "@example.test";
    }

    private String registerCustomer(String email, String password) throws Exception {
        String normalized = email.trim().toLowerCase();
        createdEmails.add(normalized);
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test User","email":"%s","password":"%s","confirmPassword":"%s"}
                                """.formatted(normalized, password, password)))
                .andExpect(status().isCreated());
        return normalized;
    }

    private String createDirectUser(String email, String password, String role) {
        String normalized = email.trim().toLowerCase();
        createdEmails.add(normalized);
        String bcrypt = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(10).encode(password);
        db.update(
                "insert into users (id, email, password_hash, full_name, role, enabled) values (?, ?, ?, ?, ?, true)",
                UUID.randomUUID(), normalized, bcrypt, "Seed " + role, role);
        return normalized;
    }

    private LoginSession login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new LoginSession(
                json.path("data").path("accessToken").asText(),
                result.getResponse().getCookie(AuthController.REFRESH_COOKIE_NAME)
        );
    }

    private record LoginSession(String accessToken, Cookie refreshCookie) {}
}
