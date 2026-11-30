package vn.edu.hcmus.helpdesk.common.security;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

/**
 * Request-scoped holder for {@link ActorPrincipal}.
 * Populated by JwtAuthenticationFilter (Module Identity) or by test/dev mock headers.
 */
public final class ActorContext {
    public static final String REQUEST_ATTR = ActorPrincipal.class.getName();
    private static final ThreadLocal<ActorPrincipal> CURRENT = new ThreadLocal<>();

    private ActorContext() {}

    public static void set(ActorPrincipal actor, HttpServletRequest request) {
        CURRENT.set(actor);
        if (request != null) {
            request.setAttribute(REQUEST_ATTR, actor);
        }
    }

    public static Optional<ActorPrincipal> get(HttpServletRequest request) {
        ActorPrincipal threadActor = CURRENT.get();
        if (threadActor != null) {
            return Optional.of(threadActor);
        }
        if (request != null && request.getAttribute(REQUEST_ATTR) instanceof ActorPrincipal reqActor) {
            return Optional.of(reqActor);
        }
        return Optional.empty();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
