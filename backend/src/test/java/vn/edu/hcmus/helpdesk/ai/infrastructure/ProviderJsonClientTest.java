package vn.edu.hcmus.helpdesk.ai.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.hcmus.helpdesk.common.error.ErrorCode.AI_PROVIDER_ERROR;
import static vn.edu.hcmus.helpdesk.common.error.ErrorCode.AI_PROVIDER_TIMEOUT;
import static vn.edu.hcmus.helpdesk.common.error.ErrorCode.AI_RATE_LIMITED;

class ProviderJsonClientTest {
    private static final Duration REMAINING = Duration.ofSeconds(5);
    private final ProviderJsonClient client = new ProviderJsonClient(new ObjectMapper(), "fixture-key",
            Duration.ofSeconds(5));

    @Test
    void acceptsOneValidResponseObject() throws IOException {
        var server = providerReturning(200, "{\"content\":\"Bảo hành tivi 👍 �\"}", 0);
        try {
            assertThat(client.post(endpoint(server), Map.of(), REMAINING).path("content").textValue())
                    .isEqualTo("Bảo hành tivi 👍 �");
        } finally {
            server.stop(0);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"model\":\"other\",\"model\":\"expected\"}", "{\"choices\":[]} {\"choices\":[]}"})
    void rejectsAmbiguousProviderResponses(String response) throws IOException {
        assertError(200, response, AI_PROVIDER_ERROR);
    }

    @ParameterizedTest
    @ValueSource(strings = {"c328", "ff", "c0af", "eda080", "f4908080", "e282"})
    void rejectsMalformedUtf8InsteadOfReplacingProviderContent(String hex) throws IOException {
        byte[] prefix = "{\"content\":\"".getBytes(StandardCharsets.UTF_8);
        byte[] invalid = HexFormat.of().parseHex(hex);
        byte[] suffix = "\"}".getBytes(StandardCharsets.UTF_8);
        byte[] response = ByteBuffer.allocate(prefix.length + invalid.length + suffix.length)
                .put(prefix).put(invalid).put(suffix).array();
        assertError(providerReturning(200, response, 0), REMAINING, AI_PROVIDER_ERROR);
    }

    @Test
    void rejectsAnOversizedResponseEvenWhenTheJsonIsValid() throws IOException {
        assertError(200, "{\"metadata\":\"" + "a".repeat(300_000) + "\"}", AI_PROVIDER_ERROR);
    }

    @Test
    void keepsTheProviderStatusWithoutParsingItsErrorBody() throws IOException {
        assertError(429, "a".repeat(300_000), AI_RATE_LIMITED);
        assertError(500, "not JSON", AI_PROVIDER_ERROR);
        assertError(401, "private provider detail", AI_PROVIDER_ERROR);
    }

    @Test
    void retriesServiceUnavailableOnceAndReturnsTheSuccessfulResponse() throws IOException {
        var requests = new AtomicInteger();
        var server = providerReturning(() -> requests.incrementAndGet() == 1 ? 503 : 200,
                "{\"content\":\"ok\"}".getBytes(StandardCharsets.UTF_8), 0);
        try {
            long start = System.nanoTime();
            assertThat(client.post(endpoint(server), Map.of(), REMAINING).path("content").asText()).isEqualTo("ok");
            assertThat(requests.get()).isEqualTo(2);
            assertThat(System.nanoTime() - start).isGreaterThanOrEqualTo(Duration.ofMillis(500).toNanos());
        } finally {
            server.stop(0);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {503, 429, 500})
    void onlyRetriesServiceUnavailableAndStopsAfterTwoRequests(int status) throws IOException {
        var requests = new AtomicInteger();
        var server = providerReturning(() -> {
            requests.incrementAndGet();
            return status;
        }, new byte[0], 0);
        assertError(server, REMAINING, status == 429 ? AI_RATE_LIMITED : AI_PROVIDER_ERROR);
        assertThat(requests.get()).isEqualTo(status == 503 ? 2 : 1);
    }

    @Test
    void returnsProviderErrorWithinTheDeadlineWhenTheRetryDelayCannotFit() throws IOException {
        var requests = new AtomicInteger();
        var server = providerReturning(() -> {
            requests.incrementAndGet();
            return 503;
        }, new byte[0], 0);
        var remaining = Duration.ofMillis(400);
        long start = System.nanoTime();
        assertError(server, remaining, AI_PROVIDER_ERROR);
        assertThat(System.nanoTime() - start).isLessThan(remaining.toNanos());
        assertThat(requests.get()).isEqualTo(1);
    }

    /** TC-AI-05: a provider slower than the remaining budget fails as AI_PROVIDER_TIMEOUT. */
    @Test
    void tcAi05SlowProviderTimesOut() throws IOException {
        assertError(providerReturning(200, "{}".getBytes(StandardCharsets.UTF_8), 1000), Duration.ofMillis(100),
                AI_PROVIDER_TIMEOUT);
    }

    private void assertError(int status, String response, ErrorCode code) throws IOException {
        assertError(providerReturning(status, response, 0), REMAINING, code);
    }

    private void assertError(HttpServer server, Duration remaining, ErrorCode code) {
        try {
            assertThatThrownBy(() -> client.post(endpoint(server), Map.of(), remaining))
                    .isInstanceOfSatisfying(AppException.class,
                            error -> assertThat(error.getErrorCode()).isEqualTo(code));
        } finally {
            server.stop(0);
        }
    }

    private static HttpServer providerReturning(int status, String response, long delayMs) throws IOException {
        return providerReturning(status, response.getBytes(StandardCharsets.UTF_8), delayMs);
    }

    private static HttpServer providerReturning(int status, byte[] response, long delayMs) throws IOException {
        return providerReturning(() -> status, response, delayMs);
    }

    private static HttpServer providerReturning(IntSupplier status, byte[] response, long delayMs) throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/provider", exchange -> {
            try (exchange) {
                exchange.getRequestBody().readAllBytes();
                if (delayMs > 0) Thread.sleep(delayMs);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(status.getAsInt(), 0);
                exchange.getResponseBody().write(response);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        });
        server.start();
        return server;
    }

    private static URI endpoint(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/provider");
    }
}
