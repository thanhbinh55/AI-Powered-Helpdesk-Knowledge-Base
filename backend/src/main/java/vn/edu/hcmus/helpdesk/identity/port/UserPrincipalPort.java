package vn.edu.hcmus.helpdesk.identity.port;

import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

/**
 * Public Port of Module Identity (Template 2 Section 3.3.1, Figure 3.3b).
 * Invoked by JwtAuthenticationFilter to verify that the authenticated account still exists and has enabled = true.
 */
public interface UserPrincipalPort {

    ActorPrincipal loadActiveActor(UUID userId);
}
