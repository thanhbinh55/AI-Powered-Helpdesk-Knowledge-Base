package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorEnvelope;
import vn.edu.hcmus.helpdesk.common.security.ActorContext;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider.ParsedAccessToken;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Gatekeeper filter for {@code /api/v1/**} (Template 2 Section 3.1.5 & 3.3.1).
 * Validates Bearer Access JWT, verifies the account is still enabled via {@link UserPrincipalPort},
 * and populates {@link ActorContext} for downstream Controllers.
 */
@Component
@ConditionalOnBean(UserPrincipalPort.class)
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            "/api/v1/health"
    );

    private final JwtTokenProvider jwtTokenProvider;
    private final UserPrincipalPort userPrincipalPort;
    private final ObjectMapper objectMapper;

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
                ActorPrincipal actor = userPrincipalPort.loadActiveActor(parsed.userId());
                ActorContext.set(actor, request);
            }
            filterChain.doFilter(request, response);
        } catch (AppException ex) {
            writeErrorResponse(request, response, ex);
        } finally {
            ActorContext.clear();
        }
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
