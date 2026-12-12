package vn.edu.hcmus.helpdesk.ticket.application;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Identifies an OPEN version shown to this Agent. A receipt grants no access to the ticket. */
@Component
final class ClaimReceipt {
    private final SecretKeySpec key;

    ClaimReceipt(@Value("${app.jwt.secret}") String secret) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    String issue(UUID agent, UUID ticket, long version) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            String observation = "ticket-claim:v1:" + agent + ":" + ticket + ":" + version;
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(observation.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Cannot sign ticket claim receipt", ex);
        }
    }

    boolean matches(String receipt, UUID agent, UUID ticket, long version) {
        return receipt != null && receipt.length() == 43 && MessageDigest.isEqual(
                receipt.getBytes(StandardCharsets.US_ASCII), issue(agent, ticket, version).getBytes(StandardCharsets.US_ASCII));
    }
}
