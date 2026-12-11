package vn.edu.hcmus.helpdesk.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.identity.api.AdminAgentController;
import vn.edu.hcmus.helpdesk.identity.api.AuthController;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.LoginRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.RegisterRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.AgentStatusFilter;
import vn.edu.hcmus.helpdesk.identity.api.dto.UserDtos.ChangePasswordRequest;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService;
import vn.edu.hcmus.helpdesk.identity.application.UserApplicationService;
import vn.edu.hcmus.helpdesk.identity.domain.AuthSession;
import vn.edu.hcmus.helpdesk.identity.domain.User;
import vn.edu.hcmus.helpdesk.identity.infrastructure.AuthSessionRepository;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtAuthenticationFilter;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.infrastructure.UserRepository;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for Identity, JWT, and RBAC security rules (SCRUM-45: TC-ID-01..06).
 * Runs fast without requiring PostgreSQL.
 */
class IdentitySecurityUnitTest {

    private static final String UNIT_TEST_SIGNING_KEY =
            "clarune-ci-only-signing-key-for-tests";

    private UserRepository userRepository;
    private AuthSessionRepository authSessionRepository;
    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private AuthApplicationService authService;
    private UserApplicationService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        authSessionRepository = mock(AuthSessionRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(10);
        jwtTokenProvider = new JwtTokenProvider(UNIT_TEST_SIGNING_KEY, 900L, 604800L);
        authService = new AuthApplicationService(
                userRepository, authSessionRepository, passwordEncoder, jwtTokenProvider);
        userService = new UserApplicationService(
                userRepository, authSessionRepository, passwordEncoder);
    }

    @Test
    void tcId01_registerNormalizesEmailForcesCustomerRoleAndRejectsCaseInsensitiveDuplicate() {
        when(userRepository.existsByEmailIgnoreCase("minh.tran@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var created = authService.register(new RegisterRequest(
                "Minh Tran",
                "  Minh.Tran@Example.COM  ",
                "Secret@123",
                "Secret@123"
        ));

        assertThat(created.email()).isEqualTo("minh.tran@example.com");
        assertThat(created.role()).isEqualTo(UserRole.CUSTOMER);
        assertThat(created.enabled()).isTrue();

        when(userRepository.existsByEmailIgnoreCase("minh.tran@example.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "Minh Duplicate",
                "MINH.TRAN@example.com",
                "Secret@123",
                "Secret@123"
        )))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);
                    assertThat(appEx.getHttpStatus().value()).isEqualTo(409);
                });
    }

    @Test
    void tcId02_loginUsesBCryptAndReturnsIdenticalGenericError() {
        String bcryptHash = passwordEncoder.encode("Correct@123");
        assertThat(bcryptHash).startsWith("$2");
        User customer = User.createCustomer(
                "user@example.com", bcryptHash, "Normal User", Instant.now());

        when(userRepository.findByEmailIgnoreCaseForUpdate("unknown@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCaseForUpdate("user@example.com")).thenReturn(Optional.of(customer));

        AppException unknownEx = catchAppException(() ->
                authService.login(new LoginRequest("unknown@example.com", "Wrong@123")));
        AppException wrongPassEx = catchAppException(() ->
                authService.login(new LoginRequest("user@example.com", "Wrong@123")));

        assertThat(unknownEx.getHttpStatus().value()).isEqualTo(401);
        assertThat(wrongPassEx.getHttpStatus().value()).isEqualTo(401);
        assertThat(unknownEx.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        assertThat(wrongPassEx.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        assertThat(unknownEx.getMessage()).isEqualTo(wrongPassEx.getMessage());
    }

    @Test
    void tcId03_refreshRotationRevokesOldTokenAndRejectsReuse() {
        User customer = User.createCustomer(
                "rotate@example.com", passwordEncoder.encode("Pass@1234"), "Rotate User", Instant.now());
        String rawOldToken = "old_opaque_refresh_token_123";
        String oldHash = jwtTokenProvider.hashRefreshToken(rawOldToken);
        AuthSession activeSession = AuthSession.create(
                customer.getId(), oldHash, Instant.now().plusSeconds(3600), Instant.now());

        when(authSessionRepository.findByRefreshTokenHashForUpdate(oldHash)).thenReturn(Optional.of(activeSession));
        when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(authSessionRepository.save(any(AuthSession.class))).thenAnswer(inv -> inv.getArgument(0));

        var rotated = authService.rotateRefreshSession(rawOldToken);

        assertThat(rotated.rawRefreshToken()).isNotBlank().isNotEqualTo(rawOldToken);
        assertThat(rotated.body().accessToken()).isNotBlank();
        assertThat(activeSession.getRevokedAt()).isNotNull();

        assertThatThrownBy(() -> authService.rotateRefreshSession(rawOldToken))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getHttpStatus().value()).isEqualTo(401);
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.REFRESH_TOKEN_REVOKED);
                });
    }

    @Test
    void tcId04_jwtFilterBlocksDisabledAgentImmediately() throws Exception {
        User agent = User.createAgent(
                "agent@example.com", passwordEncoder.encode("Pass@1234"), "Agent One", Instant.now());
        String validJwt = jwtTokenProvider.generateAccessToken(agent, Instant.now());

        UserPrincipalPort principalPort = mock(UserPrincipalPort.class);
        when(principalPort.loadActiveActor(agent.getId()))
                .thenThrow(AppException.forbidden(ErrorCode.ACCOUNT_DISABLED, "Tài khoản đã bị vô hiệu hóa"));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                jwtTokenProvider, principalPort, new ObjectMapper().findAndRegisterModules());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/me");
        request.addHeader("Authorization", "Bearer " + validJwt);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("ACCOUNT_DISABLED");
        verifyNoInteractions(chain);
    }

    @Test
    void tcId05_adminAgentControllerRejectsCustomerAndAgent() {
        AdminAgentController controller = new AdminAgentController(userService);
        ActorPrincipal customer = new ActorPrincipal(UUID.randomUUID(), "c@example.com", UserRole.CUSTOMER, true);
        ActorPrincipal agent = new ActorPrincipal(UUID.randomUUID(), "a@example.com", UserRole.AGENT, true);

        assertThatThrownBy(() -> controller.listAgents(customer, AgentStatusFilter.ALL, 0, 20))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getHttpStatus().value()).isEqualTo(403));

        assertThatThrownBy(() -> controller.listAgents(agent, AgentStatusFilter.ALL, 0, 20))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getHttpStatus().value()).isEqualTo(403));
    }

    @Test
    void tcId06_changePasswordRejectsWrongCurrentPasswordWithBadRequest() {
        User user = User.createCustomer(
                "me@example.com", passwordEncoder.encode("Current@123"), "Me", Instant.now());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.changePassword(
                user.getId(),
                new ChangePasswordRequest("WrongCurrent@123", "NewPass@123", "NewPass@123")))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getHttpStatus().value()).isEqualTo(400);
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
                    assertThat(appEx.getDetails()).containsKey("currentPassword");
                });
    }

    @Test
    void lockoutTriggersAfterFiveFailedAttemptsAndResetsAfterUnlock() {
        String validPass = "Pass-" + UUID.randomUUID();
        String wrongPass = "Wrong-" + UUID.randomUUID();
        User customer = User.createCustomer(
                "lock@example.com", passwordEncoder.encode(validPass), "Lock User", Instant.now());

        when(userRepository.findByEmailIgnoreCaseForUpdate("lock@example.com")).thenReturn(Optional.of(customer));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authSessionRepository.save(any(AuthSession.class))).thenAnswer(inv -> inv.getArgument(0));

        for (int i = 1; i <= 4; i++) {
            AppException ex = catchAppException(() ->
                    authService.login(new LoginRequest("lock@example.com", wrongPass)));
            assertThat(ex.getHttpStatus().value()).isEqualTo(401);
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);
        }

        AppException lockedEx = catchAppException(() ->
                authService.login(new LoginRequest("lock@example.com", wrongPass)));
        assertThat(lockedEx.getHttpStatus().value()).isEqualTo(423);
        assertThat(lockedEx.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_LOCKED);
        assertThat(lockedEx.getMessage()).contains("nhập sai mật khẩu 5 lần");
        assertThat(lockedEx.getDetails()).containsKey("lockedUntil");

        AppException stillLockedEx = catchAppException(() ->
                authService.login(new LoginRequest("lock@example.com", validPass)));
        assertThat(stillLockedEx.getHttpStatus().value()).isEqualTo(423);

        customer.resetLoginLockout(Instant.now());
        var issued = authService.login(new LoginRequest("lock@example.com", validPass));
        assertThat(issued.body().accessToken()).isNotBlank();
        assertThat(customer.getFailedLoginAttempts()).isZero();
        assertThat(customer.getLockedUntil()).isNull();
    }

    @Test
    void findLeastLoadedEnabledAgentMapsRepositoryResult() {
        UUID agentId = UUID.randomUUID();
        when(userRepository.findLeastLoadedEnabledAgent())
                .thenReturn(java.util.List.<Object[]>of(new Object[]{agentId, "Agent Ranh", 2L}));

        var candidate = userService.findLeastLoadedEnabledAgent();

        assertThat(candidate).isPresent();
        assertThat(candidate.get().id()).isEqualTo(agentId);
        assertThat(candidate.get().fullName()).isEqualTo("Agent Ranh");
        assertThat(candidate.get().openTicketCount()).isEqualTo(2L);
    }

    @Test
    void logoutWithExpiredJwtBypassesJwtFilter() throws Exception {
        UserPrincipalPort principalPort = mock(UserPrincipalPort.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                jwtTokenProvider, principalPort, new ObjectMapper().findAndRegisterModules());
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/logout");
        request.addHeader("Authorization", "Bearer invalid.expired.jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(chain).doFilter(request, response);
        verifyNoInteractions(principalPort);
    }

    @Test
    void authControllerEnforcesCsrfOriginAndSetsSecureCookieOnHttps() {
        AuthApplicationService mockAuthService = mock(AuthApplicationService.class);
        AuthController controller = new AuthController(
                mockAuthService,
                false,
                "http://localhost:5173,https://clarune.example.com"
        );

        MockHttpServletRequest evilReq = new MockHttpServletRequest("POST", "/api/v1/auth/refresh");
        evilReq.addHeader("Origin", "https://evil.attacker.test");
        assertThatThrownBy(() -> controller.refresh("some-token", evilReq))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getHttpStatus().value()).isEqualTo(403));

        MockHttpServletRequest httpsLogout = new MockHttpServletRequest("POST", "/api/v1/auth/logout");
        httpsLogout.addHeader("Origin", "https://clarune.example.com");
        httpsLogout.addHeader("X-Forwarded-Proto", "https");
        var resp = controller.logout("some-token", httpsLogout);
        assertThat(resp.getStatusCode().value()).isEqualTo(204);
        assertThat(resp.getHeaders().getFirst("Set-Cookie")).contains("HttpOnly").contains("Secure");
    }

    @Test
    void unauthenticatedApiRequestIsRejectedByJwtFilter() throws Exception {
        UserPrincipalPort principalPort = mock(UserPrincipalPort.class);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                jwtTokenProvider, principalPort, new ObjectMapper().findAndRegisterModules());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED");
        verifyNoInteractions(chain);
    }

    @Test
    void disabledUserWithWrongPasswordReturnsInvalidCredentials() {
        User disabled = User.createCustomer(
                "off@example.com", passwordEncoder.encode("Right@123"), "Disabled User", Instant.now());
        disabled.setEnabled(false, Instant.now());
        when(userRepository.findByEmailIgnoreCaseForUpdate("off@example.com")).thenReturn(Optional.of(disabled));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AppException wrongEx = catchAppException(() ->
                authService.login(new LoginRequest("off@example.com", "Wrong@123")));
        assertThat(wrongEx.getHttpStatus().value()).isEqualTo(401);
        assertThat(wrongEx.getErrorCode()).isEqualTo(ErrorCode.INVALID_CREDENTIALS);

        AppException rightEx = catchAppException(() ->
                authService.login(new LoginRequest("off@example.com", "Right@123")));
        assertThat(rightEx.getHttpStatus().value()).isEqualTo(403);
        assertThat(rightEx.getErrorCode()).isEqualTo(ErrorCode.ACCOUNT_DISABLED);
    }

    private AppException catchAppException(Runnable action) {
        try {
            action.run();
        } catch (AppException ex) {
            return ex;
        }
        throw new AssertionError("Expected AppException to be thrown");
    }
}
