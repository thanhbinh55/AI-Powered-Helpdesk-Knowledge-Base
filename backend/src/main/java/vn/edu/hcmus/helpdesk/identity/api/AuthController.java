package vn.edu.hcmus.helpdesk.identity.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.AuthTokenResponse;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.LoginRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.StartRegistration;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.EmailRequest;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.EmailRequestAccepted;
import vn.edu.hcmus.helpdesk.identity.api.dto.AuthDtos.CompleteEmailAction;
import vn.edu.hcmus.helpdesk.identity.application.IdentityEmailService;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityRateLimits;
import vn.edu.hcmus.helpdesk.identity.infrastructure.IdentityAuthRateConfig;
import org.springframework.core.env.Environment;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService;
import vn.edu.hcmus.helpdesk.identity.application.AuthApplicationService.IssuedAuthTokens;

import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Authentication REST Controller ({@code /api/v1/auth/*}).
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "clarune_refresh_token";

    private final AuthApplicationService authApplicationService;
    private final boolean cookieSecure;
    private final IdentityEmailService emailActions;
    private final IdentityRateLimits limits;
    private final Environment config;
    private final Set<String> allowedOrigins;

    @Autowired
    public AuthController(
            AuthApplicationService authApplicationService, IdentityEmailService emailActions,
            IdentityRateLimits limits, Environment config,
            @Value("${app.security.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String allowedOriginsCsv
    ) {
        this.authApplicationService = authApplicationService;
        this.emailActions = emailActions;
        this.limits = limits;
        this.config = config;
        this.cookieSecure = cookieSecure;
        this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(AuthController::extractOrigin)
                .filter(s -> s != null && !s.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<EmailRequestAccepted>> register(@Valid @RequestBody StartRegistration request) {
        emailActions.startRegistration(request.email(), request.fullName());
        return verificationRequested();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<EmailRequestAccepted>> resend(@Valid @RequestBody EmailRequest request) {
        emailActions.resendVerification(request.email());
        return verificationRequested();
    }

    private ResponseEntity<ApiResponse<EmailRequestAccepted>> verificationRequested() {
        return ResponseEntity.accepted()
                .body(ApiResponse.of(new EmailRequestAccepted(emailActions.verificationResendDelaySeconds())));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<Void> verify(@Valid @RequestBody CompleteEmailAction request) {
        emailActions.verify(request.token(), request.password(), request.confirmPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgot(@Valid @RequestBody EmailRequest request) {
        emailActions.requestReset(request.email());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> reset(@Valid @RequestBody CompleteEmailAction request) {
        emailActions.reset(request.token(), request.password(), request.confirmPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest
    ) {
        IssuedAuthTokens issued = authApplicationService.login(request);
        ResponseCookie cookie = buildRefreshCookie(
                issued.rawRefreshToken(),
                issued.refreshMaxAgeSeconds(),
                isSecureRequest(servletRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of(issued.body()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest servletRequest
    ) {
        enforceTrustedOrigin(servletRequest);
        IssuedAuthTokens rotated = authApplicationService.rotateRefreshSession(refreshToken, family ->
                limits.require("refresh-family", family.toString(), IdentityAuthRateConfig.max(config, "refresh-family", 10), 60));
        ResponseCookie cookie = buildRefreshCookie(
                rotated.rawRefreshToken(),
                rotated.refreshMaxAgeSeconds(),
                isSecureRequest(servletRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.of(rotated.body()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest servletRequest
    ) {
        enforceTrustedOrigin(servletRequest);
        authApplicationService.logout(refreshToken);
        ResponseCookie cleared = buildRefreshCookie("", 0, isSecureRequest(servletRequest));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .build();
    }

    private boolean isSecureRequest(HttpServletRequest request) {
        if (cookieSecure) {
            return true;
        }
        if (request == null) {
            return false;
        }
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        return request.isSecure() || "https".equalsIgnoreCase(forwardedProto);
    }

    private void enforceTrustedOrigin(HttpServletRequest request) {
        if (request == null) {
            return;
        }
        String originHeader = request.getHeader(HttpHeaders.ORIGIN);
        String candidate = (originHeader != null && !originHeader.isBlank())
                ? originHeader
                : request.getHeader(HttpHeaders.REFERER);
        if (candidate == null || candidate.isBlank()) {
            return;
        }
        String normalizedOrigin = extractOrigin(candidate);
        if (normalizedOrigin == null || (!allowedOrigins.contains(normalizedOrigin) && !isSameOrigin(request, normalizedOrigin))) {
            throw AppException.forbidden(
                    ErrorCode.FORBIDDEN,
                    "Nguồn yêu cầu không hợp lệ (CSRF)"
            );
        }
    }

    private static boolean isSameOrigin(HttpServletRequest request, String normalizedOrigin) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean defaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        String serverOrigin = defaultPort
                ? (scheme + "://" + host).toLowerCase()
                : (scheme + "://" + host + ":" + port).toLowerCase();
        return serverOrigin.equals(normalizedOrigin);
    }

    private static String extractOrigin(String raw) {
        try {
            URI uri = URI.create(raw.trim());
            if (uri.getScheme() == null || uri.getHost() == null) {
                return null;
            }
            int port = uri.getPort();
            boolean defaultPort = port < 0
                    || ("http".equalsIgnoreCase(uri.getScheme()) && port == 80)
                    || ("https".equalsIgnoreCase(uri.getScheme()) && port == 443);
            return defaultPort
                    ? (uri.getScheme() + "://" + uri.getHost()).toLowerCase()
                    : (uri.getScheme() + "://" + uri.getHost() + ":" + port).toLowerCase();
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds, boolean secure) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .path("/api/v1/auth")
                .sameSite("Lax")
                .maxAge(maxAgeSeconds)
                .build();
    }
}
