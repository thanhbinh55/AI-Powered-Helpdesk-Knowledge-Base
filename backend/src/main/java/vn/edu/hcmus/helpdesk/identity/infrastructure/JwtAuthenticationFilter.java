package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.common.error.ErrorEnvelope;
import vn.edu.hcmus.helpdesk.common.security.ActorContext;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActorArgumentResolver;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider.ParsedAccessToken;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Gatekeeper filter for {@code /api/v1/**} (Template 2 Section 3.1.5 & 3.3.1).
 * Validates Bearer Access JWT, verifies the account is still enabled via {@link UserPrincipalPort},
 * rejects unauthenticated API requests early, and populates {@link ActorContext} for downstream Controllers.
 */
@Component
@ConditionalOnBean(UserPrincipalPort.class)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/resend-verification",
            "/api/v1/auth/verify-email",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            "/api/v1/health",
            "/api/v1/health/db"
    );

    private final JwtTokenProvider jwtTokenProvider;
    private final UserPrincipalPort userPrincipalPort;
    private final ObjectMapper objectMapper;
    private final boolean allowDevActorHeaders;

    public JwtAuthenticationFilter(
            JwtTokenProvider jwtTokenProvider,
            UserPrincipalPort userPrincipalPort,
            ObjectMapper objectMapper
    ) {
        this(jwtTokenProvider, userPrincipalPort, objectMapper, false);
    }

    @Autowired
    public JwtAuthenticationFilter(
            JwtTokenProvider jwtTokenProvider,
            UserPrincipalPort userPrincipalPort,
            ObjectMapper objectMapper,
            @Value("${app.security.allow-dev-actor-headers:false}") boolean allowDevActorHeaders
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userPrincipalPort = userPrincipalPort;
        this.objectMapper = objectMapper;
        this.allowDevActorHeaders = allowDevActorHeaders;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod()) || PUBLIC_PATHS.contains(path);
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                ParsedAccessToken parsed = jwtTokenProvider.parseAccessToken(token);
                ActorPrincipal actor = userPrincipalPort.loadTokenActor(parsed.userId(), parsed.credentialVersion());
                ActorContext.set(actor, request);
            } else if (request.getRequestURI().startsWith("/api/v1/") && !hasValidDevActorHeaders(request)) {
                throw AppException.unauthorized(
                        ErrorCode.UNAUTHORIZED,
                        "Yêu cầu đăng nhập hợp lệ để thực hiện thao tác này"
                );
            }
            filterChain.doFilter(request, response);
        } catch (AppException ex) {
            writeErrorResponse(request, response, ex);
        } finally {
            ActorContext.clear();
        }
    }

    private boolean hasValidDevActorHeaders(HttpServletRequest request) {
        if (!allowDevActorHeaders) {
            return false;
        }
        String rawId = request.getHeader(CurrentActorArgumentResolver.HEADER_ACTOR_ID);
        String rawRole = request.getHeader(CurrentActorArgumentResolver.HEADER_ACTOR_ROLE);
        return rawId != null && !rawId.isBlank() && rawRole != null && !rawRole.isBlank();
    }

    private void writeErrorResponse(HttpServletRequest request, HttpServletResponse response, AppException ex)
            throws IOException {
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        ErrorEnvelope envelope = ErrorEnvelope.of(ex.getErrorCode(), ex.getMessage(), requestId, ex.getDetails());
        response.setStatus(ex.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(envelope));
    }
}
