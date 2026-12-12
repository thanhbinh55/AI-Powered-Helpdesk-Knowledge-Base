package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class AbstractEmailCheck {
    private static final Logger log = LoggerFactory.getLogger(AbstractEmailCheck.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private final ObjectMapper json;
    private final HttpClient client;
    private final URI endpoint;
    private final String apiKey;
    private boolean inFlight;
    private long nextCallNanos = System.nanoTime();
    private long pausedUntilNanos = nextCallNanos;

    @Autowired
    AbstractEmailCheck(ObjectMapper json, @Value("${app.identity.abstract-email-api-key:}") String apiKey) {
        this(json, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build(),
                URI.create("https://emailreputation.abstractapi.com/v1/"), apiKey);
    }

    AbstractEmailCheck(ObjectMapper json, HttpClient client, URI endpoint, String apiKey) {
        this.json = json;
        this.client = client;
        this.endpoint = endpoint;
        this.apiKey = apiKey.strip();
    }

    public enum Problem {
        NONE, INACTIVE_MAILBOX, MAIL_DOMAIN_UNAVAILABLE, BUSY
    }

    private enum Start { ALLOWED, BUSY, PAUSED }

    public Problem check(String email) {
        if (apiKey.isEmpty()) return Problem.NONE;
        Start start = tryStart();
        if (start == Start.PAUSED) return Problem.NONE;
        if (start == Start.BUSY) return Problem.BUSY;

        try {
            URI uri = UriComponentsBuilder.fromUri(endpoint)
                    .queryParam("api_key", "{key}")
                    .queryParam("email", "{email}")
                    .queryParam("fields", "email_deliverability")
                    .encode().buildAndExpand(apiKey, email).toUri();
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(REQUEST_TIMEOUT)
                    .header("Accept", "application/json").GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Abstract email check returned HTTP {}", response.statusCode());
                if (response.statusCode() == 429) {
                    delayNextCheck();
                    return Problem.BUSY;
                }
                if (response.statusCode() == 401 || response.statusCode() == 403 || response.statusCode() == 422) {
                    pauseChecks();
                }
                return Problem.NONE;
            }
            var result = json.readTree(response.body());
            if (result == null) return Problem.NONE;
            var delivery = result.path("email_deliverability");
            if (!email.equalsIgnoreCase(result.path("email_address").asText())
                    || !"undeliverable".equals(delivery.path("status").asText())) {
                return Problem.NONE;
            }
            return switch (delivery.path("status_detail").asText()) {
                case "invalid_mailbox" -> Problem.INACTIVE_MAILBOX;
                case "dns_record_not_found" -> Problem.MAIL_DOMAIN_UNAVAILABLE;
                default -> Problem.NONE;
            };
        } catch (IOException exception) {
            log.warn("Abstract email check unavailable ({})", exception.getClass().getSimpleName());
            return Problem.NONE;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Problem.NONE;
        } finally {
            finish();
        }
    }

    private synchronized Start tryStart() {
        long now = System.nanoTime();
        if (now - pausedUntilNanos < 0) return Start.PAUSED;
        if (inFlight || now - nextCallNanos < 0) return Start.BUSY;
        inFlight = true;
        nextCallNanos = now + Duration.ofMillis(1250).toNanos();
        return Start.ALLOWED;
    }

    private synchronized void delayNextCheck() {
        nextCallNanos = System.nanoTime() + Duration.ofSeconds(2).toNanos();
    }

    private synchronized void pauseChecks() {
        pausedUntilNanos = System.nanoTime() + Duration.ofMinutes(5).toNanos();
    }

    private synchronized void finish() {
        inFlight = false;
    }
}
