package vn.edu.hcmus.helpdesk.common.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.MethodParameter;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.util.Optional;
import java.util.UUID;

/**
 * Resolves {@link ActorPrincipal} parameters in any Controller method across all modules
 * (annotated with {@link CurrentActor} or typed as {@link ActorPrincipal}).
 *
 * Resolution order:
 * 1. {@link ActorContext} populated by Module Identity's JwtAuthenticationFilter.
 * 2. Fallback development/test headers (X-Actor-Id, X-Actor-Email, X-Actor-Role, X-Actor-Enabled)
 *    so Ticket, Knowledge, and AI controllers can be developed and tested in parallel.
 */
@Component
public class CurrentActorArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String HEADER_ACTOR_ID = "X-Actor-Id";
    public static final String HEADER_ACTOR_EMAIL = "X-Actor-Email";
    public static final String HEADER_ACTOR_ROLE = "X-Actor-Role";
    public static final String HEADER_ACTOR_ENABLED = "X-Actor-Enabled";

    private final boolean allowDevActorHeaders;

    public CurrentActorArgumentResolver(
            @Value("${app.security.allow-dev-actor-headers:false}") boolean allowDevActorHeaders
    ) {
        this.allowDevActorHeaders = allowDevActorHeaders;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return ActorPrincipal.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    @Nullable
    public Object resolveArgument(
            @NonNull MethodParameter parameter,
            @Nullable ModelAndViewContainer mavContainer,
            @NonNull NativeWebRequest webRequest,
            @Nullable WebDataBinderFactory binderFactory
    ) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        Optional<ActorPrincipal> resolved = ActorContext.get(request)
                .or(() -> allowDevActorHeaders ? extractFromDevHeaders(request) : Optional.empty());

        if (resolved.isPresent()) {
            ActorPrincipal actor = resolved.get();
            if (!actor.enabled()) {
                throw AppException.forbidden(
                        ErrorCode.ACCOUNT_DISABLED,
                        "Tài khoản đã bị vô hiệu hóa"
                );
            }
            return actor;
        }

        CurrentActor ann = parameter.getParameterAnnotation(CurrentActor.class);
        boolean required = (ann == null) || ann.required();
        if (required) {
            throw AppException.unauthorized(
                    ErrorCode.UNAUTHORIZED,
                    "Yêu cầu đăng nhập hợp lệ để thực hiện thao tác này"
            );
        }
        return null;
    }

    private Optional<ActorPrincipal> extractFromDevHeaders(@Nullable HttpServletRequest request) {
        if (request == null) {
            return Optional.empty();
        }
        String rawId = request.getHeader(HEADER_ACTOR_ID);
        String rawRole = request.getHeader(HEADER_ACTOR_ROLE);
        if (rawId == null || rawId.isBlank() || rawRole == null || rawRole.isBlank()) {
            return Optional.empty();
        }
        try {
            UUID userId = UUID.fromString(rawId.trim());
            UserRole role = UserRole.valueOf(rawRole.trim().toUpperCase());
            String email = Optional.ofNullable(request.getHeader(HEADER_ACTOR_EMAIL))
                    .filter(s -> !s.isBlank())
                    .orElse(role.name().toLowerCase() + "@clarune.local");
            String rawEnabled = request.getHeader(HEADER_ACTOR_ENABLED);
            boolean enabled = (rawEnabled == null || rawEnabled.isBlank()) || Boolean.parseBoolean(rawEnabled.trim());
            return Optional.of(new ActorPrincipal(userId, email, role, enabled));
        } catch (IllegalArgumentException ex) {
            throw AppException.unauthorized(ErrorCode.UNAUTHORIZED, "Thông tin định danh người dùng không hợp lệ");
        }
    }
}
