package vn.edu.hcmus.helpdesk.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.mock.mockito.MockBean;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityMail;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityRateLimits;

import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.identity.api.AuthController;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.LoginRequest;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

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
@SpringBootTest(properties = "app.ai.mode=mock")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class IdentityPostgresTest {

    @MockBean IdentityMail mail;
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserPrincipalPort userPrincipalPort;
    @Autowired AuthApplicationService authApplicationService;

    private final List<String> createdEmails = new ArrayList<>();

    @BeforeEach
    void prepareMailAndRateLimits() {
        when(mail.configured()).thenReturn(true);
        db.update("DELETE FROM identity_rate_limits");
    }

    @AfterEach
    void cleanup() {
        for (String email : createdEmails) {
            db.update("delete from identity_email_actions where email = ?", email);
            db.update("delete from auth_sessions where user_id in (select id from users where email = ?)", email);
            db.update("delete from users where email = ?", email);
        }
        createdEmails.clear();
    }

    @Test
    void registrationRequiresMailboxProofAndUsesGenericDuplicateResponse() throws Exception {
        String email = uniqueEmail("tc01");
        createdEmails.add(email);
        String password = randomPassword();

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "fullName", "Nguyen Van A", "email", email.toUpperCase(), "role", "ADMIN",
                                "password", "attacker supplied password"))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.retryAfterSeconds").value(60));
        assertThat(db.queryForObject("SELECT count(*) FROM users WHERE email = ?", Long.class, email)).isZero();
        var captor = ArgumentCaptor.forClass(String.class);
        verify(mail).verification(eq(email), captor.capture());
        submitToken("verify-email", captor.getValue(), password).andExpect(status().isNoContent());
        assertThat(db.queryForObject("SELECT role FROM users WHERE email = ?", String.class, email)).isEqualTo("CUSTOMER");
        submitToken("verify-email", captor.getValue(), password).andExpect(status().isBadRequest());

        requestEmail("register", java.util.Map.of("fullName", "Duplicate User", "email", email))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.retryAfterSeconds").value(60));
        verify(mail, times(1)).verification(eq(email), anyString());
    }

    @Test
    void passwordResetProtectsTokenAndRevokesLoginSessions() throws Exception {
        String email = uniqueEmail("reset");
        String oldPassword = randomPassword();
        String newPassword = randomPassword();
        registerCustomer(email, oldPassword);
        LoginSession old = login(email, oldPassword);
        requestEmail("forgot-password", java.util.Map.of("email", uniqueEmail("missing"))).andExpect(status().isAccepted());
        requestEmail("forgot-password", java.util.Map.of("email", email)).andExpect(status().isAccepted());
        requestEmail("forgot-password", java.util.Map.of("email", email.toUpperCase())).andExpect(status().isAccepted());
        var token = ArgumentCaptor.forClass(String.class);
        verify(mail, times(1)).reset(eq(email), token.capture());
        assertThat(db.queryForObject("SELECT token_hash FROM identity_email_actions WHERE email = ?", String.class, email))
                .hasSize(64).isNotEqualTo(token.getValue());

        submitToken("verify-email", token.getValue(), newPassword).andExpect(status().isBadRequest());
        submitToken("reset-password", token.getValue(), "123456789012345").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.password").exists());
        submitToken("reset-password", token.getValue(), newPassword).andExpect(status().isNoContent());
        submitToken("reset-password", token.getValue(), newPassword).andExpect(status().isBadRequest());
        verify(mail).changed(email);
        mvc.perform(post("/api/v1/auth/refresh").cookie(old.refreshCookie())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + old.accessToken()))
                .andExpect(status().isUnauthorized());
        login(email, newPassword);
    }

    @Test
    void expiredVerificationCannotCreateAccount() throws Exception {
        String email = uniqueEmail("expired");
        createdEmails.add(email);
        requestEmail("register", java.util.Map.of("email", email, "fullName", "Test User")).andExpect(status().isAccepted());
        var token = ArgumentCaptor.forClass(String.class);
        verify(mail).verification(eq(email), token.capture());
        db.update("UPDATE identity_email_actions SET expires_at = now() - interval '1 minute' WHERE email = ?", email);
        submitToken("verify-email", token.getValue(), randomPassword()).andExpect(status().isBadRequest());
        assertThat(db.queryForObject("SELECT count(*) FROM users WHERE email = ?", Long.class, email)).isZero();
    }

    @Test
    void refreshFamilyKeepsItsQuotaAcrossTokenRotation() throws Exception {
        String email = uniqueEmail("family");
        String password = randomPassword();
        registerCustomer(email, password);
        Cookie cookie = login(email, password).refreshCookie();
        for (int index = 0; index < 10; index++) {
            cookie = mvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                    .andExpect(status().isOk()).andReturn().getResponse().getCookie(AuthController.REFRESH_COOKIE_NAME);
        }
        mvc.perform(post("/api/v1/auth/refresh").cookie(cookie))
                .andExpect(status().isTooManyRequests());
        assertThat(db.queryForObject("""
                SELECT count(DISTINCT s.family_id) FROM auth_sessions s JOIN users u ON u.id = s.user_id
                WHERE u.email = ?
                """, Long.class, email)).isEqualTo(1L);
    }

    @Test
    void invalidRequestsCountTowardIpQuotaRegardlessOfForwardedHeader() throws Exception {
        for (int index = 0; index < 5; index++) {
            mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                    .content("{}").header("X-Forwarded-For", "192.0.2." + index))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/v1/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content("{}").header("X-Forwarded-For", "192.0.2.99"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("AUTH_RATE_LIMITED"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().exists("Retry-After"));
    }

    @Test
    void registrationRateLimitHasAFiveMinuteWindow() throws Exception {
        int attempts = 0;
        // Near a fixed-window boundary, some requests can land in the previous bucket.
        while (attempts < 21) {
            var response = mvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andReturn().getResponse();
            attempts++;
            if (response.getStatus() == 429) {
                assertThat(attempts).isGreaterThanOrEqualTo(11);
                assertThat(Integer.parseInt(response.getHeader("Retry-After"))).isBetween(1, 300);
                assertThat(db.queryForObject("""
                        SELECT count(*) FROM identity_rate_limits
                        WHERE scope = 'register-ip' AND expires_at = to_timestamp((bucket + 1) * 300)
                        """, Long.class)).isPositive();
                return;
            }
            assertThat(response.getStatus()).isEqualTo(400);
        }
        throw new AssertionError("Registration rate limit did not trigger");
    }

    @Test
    void limitsAreSharedByConcurrentInstances() throws Exception {
        var one = new IdentityRateLimits(db, "test-shared-limiter");
        var two = new IdentityRateLimits(db, "test-shared-limiter");
        String subject = UUID.randomUUID().toString();
        try (var pool = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> requests = new ArrayList<>();
            for (int index = 0; index < 16; index++) {
                var limiter = index % 2 == 0 ? one : two;
                requests.add(pool.submit(() -> limiter.attempt("test", subject, 5, 3600)));
            }
            int allowed = 0;
            for (var outcome : requests) if (outcome.get() == 0) allowed++;
            assertThat(allowed).isEqualTo(5);
        }
    }

    @Test
    void tcId02_loginVerifiesBcryptHashAndHidesEmailExistence() throws Exception {
        String validPass = randomPassword();
        String wrongPass = randomPassword();
        String email = registerCustomer(uniqueEmail("tc02"), validPass);

        String hash = db.queryForObject(
                "select password_hash from users where email = ?", String.class, email);
        assertThat(hash).startsWith("$2");

        MvcResult wrongPassword = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, wrongPass)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"))
                .andReturn();

        MvcResult unknownEmail = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nobody-%s@example.test","password":"%s"}
                                """.formatted(UUID.randomUUID(), wrongPass)))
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
        String pass = randomPassword();
        String email = registerCustomer(uniqueEmail("tc03"), pass);
        LoginSession session = login(email, pass);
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
        String adminPass = randomPassword();
        String agentPass = randomPassword();
        String adminEmail = createDirectUser(uniqueEmail("admin04"), adminPass, "ADMIN");
        String adminToken = login(adminEmail, adminPass).accessToken();

        String agentEmail = uniqueEmail("agent04");
        createdEmails.add(agentEmail);
        MvcResult createdAgent = mvc.perform(post("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Support Agent","email":"%s","password":"%s"}
                                """.formatted(agentEmail, agentPass)))
                .andExpect(status().isCreated())
                .andReturn();
        String agentId = objectMapper.readTree(createdAgent.getResponse().getContentAsString())
                .path("data").path("id").asText();

        LoginSession agentSession = login(agentEmail, agentPass);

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
        String pass = randomPassword();
        String customerEmail = registerCustomer(uniqueEmail("cust05"), pass);
        String agentEmail = createDirectUser(uniqueEmail("agent05"), pass, "AGENT");
        String adminEmail = createDirectUser(uniqueEmail("admin05"), pass, "ADMIN");

        String customerToken = login(customerEmail, pass).accessToken();
        String agentToken = login(agentEmail, pass).accessToken();
        String adminToken = login(adminEmail, pass).accessToken();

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
        String oldPass = randomPassword();
        String wrongPass = randomPassword();
        String newPass = randomPassword();
        String email = registerCustomer(uniqueEmail("tc06"), oldPass);
        LoginSession oldSession = login(email, oldPass);
        String token = oldSession.accessToken();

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
                                {"currentPassword":"%s","newPassword":"%s","confirmPassword":"%s"}
                                """.formatted(wrongPass, newPass, newPass)))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/v1/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"%s","newPassword":"%s","confirmPassword":"%s"}
                                """.formatted(oldPass, newPass, newPass)))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/refresh").cookie(oldSession.refreshCookie()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REVOKED"));

        login(email, newPass);
    }

    @Test
    void spoofedDevActorHeadersAreRejectedByDefault() throws Exception {
        mvc.perform(get("/api/v1/admin/agents")
                        .header("X-Actor-Id", UUID.randomUUID().toString())
                        .header("X-Actor-Role", "ADMIN"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/tickets")
                        .header("X-Actor-Id", UUID.randomUUID().toString())
                        .header("X-Actor-Role", "ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAgentRejectsDigitsOnlyPassword() throws Exception {
        String adminPass = randomPassword();
        String adminEmail = createDirectUser(uniqueEmail("admin-pw"), adminPass, "ADMIN");
        String adminToken = login(adminEmail, adminPass).accessToken();

        mvc.perform(post("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Weak Pass Agent","email":"%s","password":"%s"}
                                """.formatted(uniqueEmail("weak"), "0".repeat(8))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lockoutAfterFiveFailedAttemptsAndAdminManualUnlock() throws Exception {
        String validPass = randomPassword();
        String wrongPass = randomPassword();
        String email = registerCustomer(uniqueEmail("lock68"), validPass);
        UUID userId = db.queryForObject("select id from users where email = ?", UUID.class, email);

        for (int i = 1; i <= 4; i++) {
            mvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"%s","password":"%s"}
                                    """.formatted(email, wrongPass)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
        }

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, wrongPass)))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.error.details.lockedUntil").isNotEmpty());

        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, validPass)))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));

        String otherCustPass = randomPassword();
        String otherCustEmail = registerCustomer(uniqueEmail("other68"), otherCustPass);
        String otherCustToken = login(otherCustEmail, otherCustPass).accessToken();
        mvc.perform(post("/api/v1/admin/users/{id}/unlock", userId)
                        .header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        String adminPass = randomPassword();
        String adminEmail = createDirectUser(uniqueEmail("admin68"), adminPass, "ADMIN");
        String adminToken = login(adminEmail, adminPass).accessToken();
        mvc.perform(post("/api/v1/admin/users/{id}/unlock", userId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email));

        login(email, validPass);
        Integer attempts = db.queryForObject(
                "select failed_login_attempts from users where id = ?", Integer.class, userId);
        assertThat(attempts).isZero();
    }

    @Test
    void findLeastLoadedEnabledAgentReturnsEnabledAgentCandidate() {
        String agentPass = randomPassword();
        createDirectUser(uniqueEmail("route-agent"), agentPass, "AGENT");

        var candidate = userPrincipalPort.findLeastLoadedEnabledAgent();

        assertThat(candidate).isPresent();
        assertThat(candidate.get().id()).isNotNull();
        assertThat(candidate.get().openTicketCount()).isGreaterThanOrEqualTo(0L);
    }

    @Test
    void adminAgentListExposesLockedStatusAndClearsAfterUnlock() throws Exception {
        String adminPass = randomPassword();
        String agentPass = randomPassword();
        String wrongPass = randomPassword();
        String adminEmail = createDirectUser(uniqueEmail("admin-listlock"), adminPass, "ADMIN");
        String agentEmail = createDirectUser(uniqueEmail("agent-listlock"), agentPass, "AGENT");
        UUID agentId = db.queryForObject("select id from users where email = ?", UUID.class, agentEmail);
        String adminToken = login(adminEmail, adminPass).accessToken();

        for (int i = 1; i <= 5; i++) {
            mvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"%s","password":"%s"}
                                    """.formatted(agentEmail, wrongPass)))
                    .andExpect(i < 5 ? status().isUnauthorized() : status().isLocked());
        }

        MvcResult listLocked = mvc.perform(get("/api/v1/admin/agents?status=ALL&size=100")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode lockedEntry = findAgentInPage(listLocked, agentId.toString());
        assertThat(lockedEntry).isNotNull();
        assertThat(lockedEntry.path("locked").asBoolean()).isTrue();
        assertThat(lockedEntry.path("lockedUntil").asText()).isNotBlank();

        mvc.perform(post("/api/v1/admin/users/{id}/unlock", agentId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        MvcResult listUnlocked = mvc.perform(get("/api/v1/admin/agents?status=ALL&size=100")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode unlockedEntry = findAgentInPage(listUnlocked, agentId.toString());
        assertThat(unlockedEntry).isNotNull();
        assertThat(unlockedEntry.path("locked").asBoolean()).isFalse();
        assertThat(unlockedEntry.path("lockedUntil").isNull()).isTrue();
    }

    @Test
    void adminAgentListFiltersBySearchQueryAndPaginatesDeterministically() throws Exception {
        String adminPass = randomPassword();
        String agentPass = randomPassword();
        String adminEmail = createDirectUser(uniqueEmail("admin-q"), adminPass, "ADMIN");
        String adminToken = login(adminEmail, adminPass).accessToken();

        String tag = UUID.randomUUID().toString().substring(0, 8);
        Set<String> expectedEmails = new HashSet<>();
        for (int i = 1; i <= 6; i++) {
            String email = createDirectUser(uniqueEmail("filtergroup-" + tag + "-" + i), agentPass, "AGENT");
            db.update("update users set full_name = ? where email = ?", "Nhân Viên " + tag + " Số " + i, email);
            expectedEmails.add(email);
        }
        String unrelated = createDirectUser(uniqueEmail("other-" + tag), agentPass, "AGENT");
        db.update("update users set full_name = ? where email = ?", "Người Ngoài Nhóm " + tag, unrelated);

        MvcResult p0 = mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "ALL")
                        .param("q", "filtergroup-" + tag)
                        .param("page", "0")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(6))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.data.length()").value(4))
                .andReturn();

        MvcResult p1 = mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "ALL")
                        .param("q", "filtergroup-" + tag)
                        .param("page", "1")
                        .param("size", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andReturn();

        Set<String> seenEmails = new HashSet<>();
        objectMapper.readTree(p0.getResponse().getContentAsString()).path("data")
                .forEach(item -> seenEmails.add(item.path("email").asText()));
        objectMapper.readTree(p1.getResponse().getContentAsString()).path("data")
                .forEach(item -> seenEmails.add(item.path("email").asText()));
        assertThat(seenEmails).containsExactlyInAnyOrderElementsOf(expectedEmails);

        mvc.perform(get("/api/v1/admin/agents")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "ALL")
                        .param("q", "%")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.email=='" + unrelated + "')]").isEmpty());
    }

    @Test
    void logoutRevokesSessionEvenWhenAccessJwtIsExpired() throws Exception {
        String pass = randomPassword();
        String email = registerCustomer(uniqueEmail("logout-exp"), pass);
        LoginSession session = login(email, pass);

        mvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer expired.invalid.jwt")
                        .cookie(session.refreshCookie()))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/auth/refresh").cookie(session.refreshCookie()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("REFRESH_TOKEN_REVOKED"));
    }

    @Test
    void refreshRejectsUntrustedOriginAndRefererHeadersWithForbidden() throws Exception {
        String pass = randomPassword();
        String email = registerCustomer(uniqueEmail("csrf-ref"), pass);
        LoginSession session = login(email, pass);

        mvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", "https://evil.attacker.test")
                        .cookie(session.refreshCookie()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/auth/refresh")
                        .header("Referer", "https://evil.attacker.test/phish")
                        .cookie(session.refreshCookie()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void concurrentRefreshRequestsOnlySucceedOnce() throws Exception {
        String pass = randomPassword();
        String email = registerCustomer(uniqueEmail("race-ref"), pass);
        LoginSession session = login(email, pass);
        String rawRefresh = session.refreshCookie().getValue();
        UUID userId = db.queryForObject("select id from users where email = ?", UUID.class, email);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger revokedFailures = new AtomicInteger();
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        authApplicationService.rotateRefreshSession(rawRefresh);
                        successes.incrementAndGet();
                    } catch (AppException ex) {
                        if (ex.getHttpStatus().value() == 401) {
                            revokedFailures.incrementAndGet();
                        }
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(successes.get()).isEqualTo(1);
        assertThat(revokedFailures.get()).isEqualTo(1);
        Integer activeSessions = db.queryForObject(
                "select count(*) from auth_sessions where user_id = ? and revoked_at is null",
                Integer.class, userId);
        assertThat(activeSessions).isEqualTo(1);
    }

    @Test
    void concurrentFailedLoginsStillTriggerLockoutAtFiveAttempts() throws Exception {
        String validPass = randomPassword();
        String wrongPass = randomPassword();
        String email = registerCustomer(uniqueEmail("race-lock"), validPass);

        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger lockedCount = new AtomicInteger();
        AtomicInteger unauthorizedCount = new AtomicInteger();
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        authApplicationService.login(new LoginRequest(email, wrongPass));
                    } catch (AppException ex) {
                        if (ex.getHttpStatus().value() == 423) {
                            lockedCount.incrementAndGet();
                        } else if (ex.getHttpStatus().value() == 401) {
                            unauthorizedCount.incrementAndGet();
                        }
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(unauthorizedCount.get()).isEqualTo(4);
        assertThat(lockedCount.get()).isEqualTo(2);
        Integer attempts = db.queryForObject(
                "select failed_login_attempts from users where email = ?", Integer.class, email);
        assertThat(attempts).isEqualTo(5);
    }

    private JsonNode findAgentInPage(MvcResult result, String agentId) throws Exception {
        JsonNode items = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        for (JsonNode item : items) {
            if (agentId.equals(item.path("id").asText())) {
                return item;
            }
        }
        return null;
    }

    private String randomPassword() {
        return "Test-" + UUID.randomUUID();
    }

    private String uniqueEmail(String prefix) {
        return prefix.toLowerCase() + "-" + UUID.randomUUID() + "@example.test";
    }

    private String registerCustomer(String email, String password) throws Exception {
        String normalized = email.trim().toLowerCase();
        createdEmails.add(normalized);
        requestEmail("register", java.util.Map.of("fullName", "Test User", "email", normalized))
                .andExpect(status().isAccepted());
        var token = ArgumentCaptor.forClass(String.class);
        verify(mail).verification(eq(normalized), token.capture());
        submitToken("verify-email", token.getValue(), password).andExpect(status().isNoContent());
        return normalized;
    }

    private org.springframework.test.web.servlet.ResultActions requestEmail(String action, java.util.Map<String, String> fields) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + action).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(fields)));
    }

    private org.springframework.test.web.servlet.ResultActions submitToken(String action, String token, String password) throws Exception {
        return requestEmail(action, java.util.Map.of("token", token, "password", password, "confirmPassword", password));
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
