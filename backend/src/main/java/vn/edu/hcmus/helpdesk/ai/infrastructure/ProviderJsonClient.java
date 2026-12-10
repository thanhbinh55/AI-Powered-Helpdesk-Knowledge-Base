package vn.edu.hcmus.helpdesk.ai.infrastructure;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import org.springframework.http.HttpStatus;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static vn.edu.hcmus.helpdesk.common.error.ErrorCode.*;

final class ProviderJsonClient {
    private static final int MAX_RESPONSE_BYTES = 256 * 1024;
    private static final long RETRY_DELAY_NANOS = TimeUnit.MILLISECONDS.toNanos(500);
    private final HttpClient client;
    private final ObjectMapper mapper;
    private final ObjectReader reader;
    private final String key;
    private final Duration timeout;

    public ProviderJsonClient(ObjectMapper mapper, String key, Duration timeout) {
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
        this.mapper = mapper;
        this.reader = mapper.readerFor(JsonNode.class)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
        this.key = key;
        this.timeout = timeout;
    }

    public JsonNode post(URI uri, Object payload, Duration remaining) {
        long deadline = System.nanoTime() + Math.min(timeout.toNanos(), remaining.toNanos());
        try {
            String body = mapper.writeValueAsString(payload);
            boolean retried = false;
            while (true) {
                long nanosLeft = deadline - System.nanoTime();
                if (nanosLeft <= 0) throw failure(retried ? AI_PROVIDER_ERROR : AI_PROVIDER_TIMEOUT);
                var request = HttpRequest.newBuilder(uri).timeout(Duration.ofNanos(nanosLeft))
                        .header("Authorization", "Bearer " + key).header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                var pending = client.sendAsync(request, ProviderJsonClient::responseBody);
                HttpResponse<String> response;
                try {
                    response = pending.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                } catch (TimeoutException | InterruptedException ex) {
                    pending.cancel(true);
                    throw ex;
                }
                int status = response.statusCode();
                if (status == 503 && !retried && deadline - System.nanoTime() > RETRY_DELAY_NANOS) {
                    retried = true;
                    TimeUnit.NANOSECONDS.sleep(RETRY_DELAY_NANOS);
                    continue;
                }
                if (status != 200) throw failure(status == 429 ? AI_RATE_LIMITED : AI_PROVIDER_ERROR);
                JsonNode decoded = reader.readValue(response.body());
                if (decoded == null || !decoded.isObject()) throw failure(AI_PROVIDER_ERROR);
                return decoded;
            }
        } catch (TimeoutException ex) {
            throw failure(AI_PROVIDER_TIMEOUT);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw failure(AI_PROVIDER_ERROR);
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof AppException error) throw error;
            throw failure(ex.getCause() instanceof HttpTimeoutException ? AI_PROVIDER_TIMEOUT : AI_PROVIDER_ERROR);
        } catch (IOException ex) {
            throw failure(AI_PROVIDER_ERROR);
        }
    }

    private static HttpResponse.BodySubscriber<String> responseBody(HttpResponse.ResponseInfo response) {
        if (response.statusCode() != 200) return HttpResponse.BodySubscribers.replacing(null);
        var delegate = HttpResponse.BodySubscribers.mapping(HttpResponse.BodySubscribers.ofByteArray(), bytes -> {
            try {
                return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            } catch (CharacterCodingException ex) {
                throw failure(AI_PROVIDER_ERROR);
            }
        });
        return new HttpResponse.BodySubscriber<>() {
            private int remainingBytes = MAX_RESPONSE_BYTES;
            private Flow.Subscription subscription;

            @Override
            public CompletionStage<String> getBody() {
                return delegate.getBody();
            }

            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                this.subscription = subscription;
                delegate.onSubscribe(subscription);
            }

            @Override
            public void onNext(List<ByteBuffer> buffers) {
                for (var buffer : buffers) {
                    remainingBytes -= buffer.remaining();
                    if (remainingBytes < 0) {
                        delegate.onError(failure(AI_PROVIDER_ERROR));
                        subscription.cancel();
                        return;
                    }
                }
                delegate.onNext(buffers);
            }

            @Override
            public void onError(Throwable error) {
                delegate.onError(error);
            }

            @Override
            public void onComplete() {
                delegate.onComplete();
            }
        };
    }

    public static void requireHttps(URI endpoint) {
        String host = endpoint.getHost();
        if (!"https".equalsIgnoreCase(endpoint.getScheme()) || host == null ||
                endpoint.getUserInfo() != null) {
            throw new IllegalArgumentException("AI provider URL must be HTTPS");
        }
        // shortcut: no DNS resolution, a hostname that resolves to a private IP still passes; add an allowlist if the
        // provider URL ever becomes user-editable.
        if ("localhost".equalsIgnoreCase(host) || "localhost.".equalsIgnoreCase(host) || isLocalIpLiteral(host)) {
            throw new IllegalArgumentException("AI provider URL must use a non-local host");
        }
    }

    private static boolean isLocalIpLiteral(String host) {
        try {
            InetAddress address;
            if (host.startsWith("[")) {
                int scope = host.indexOf('%');
                // A bracketed IPv6 literal is parsed locally by InetAddress.
                address = InetAddress.getByName(scope < 0 ? host : host.substring(0, scope) + "]");
            } else if (host.matches("[0-9.]+")) {
                String[] parts = host.split("\\.");
                byte[] octets = new byte[4];
                if (parts.length == 1) {
                    ByteBuffer.wrap(octets).putInt(Integer.parseUnsignedInt(host));
                } else {
                    for (int i = 0; i < octets.length; i++) {
                        octets[i] = (byte) Integer.parseInt(parts[i]);
                    }
                }
                address = InetAddress.getByAddress(octets);
            } else {
                return false;
            }
            byte[] bytes = address.getAddress();
            return address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress() || (bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc);
        } catch (NumberFormatException ex) {
            return false; // A decimal hostname outside the IPv4 range is not an IP literal.
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("Invalid AI provider IP literal", ex);
        }
    }

    public static AppException failure(ErrorCode code) {
        var status = switch (code) {
            case AI_RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case AI_PROVIDER_TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            default -> HttpStatus.BAD_GATEWAY;
        };
        return new AppException(code, "Không thể hoàn tất yêu cầu đến nhà cung cấp AI.", status);
    }
}
