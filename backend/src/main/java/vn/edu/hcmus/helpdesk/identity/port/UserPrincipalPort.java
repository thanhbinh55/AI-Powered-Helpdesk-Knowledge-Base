package vn.edu.hcmus.helpdesk.identity.port;

import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

/**
 * Public Port of Module Identity (Template 2 Section 3.3.1, Figure 3.3b).
 * Invoked by JwtAuthenticationFilter to verify active accounts and by Ticket auto-routing
 * to recommend the least-loaded enabled agent (SCRUM-68).
 */
public interface UserPrincipalPort {

    ActorPrincipal loadActiveActor(UUID userId);

    ActorPrincipal loadTokenActor(UUID userId, long credentialVersion);

    Optional<AgentCandidate> findLeastLoadedEnabledAgent();

    record AgentCandidate(UUID id, String fullName, long openTicketCount) {}
}
