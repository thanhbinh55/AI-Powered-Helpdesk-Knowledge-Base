package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
class GmailApiMail {
    private static final URI OAUTH_ENDPOINT = URI.create("https://oauth2.googleapis.com/token");
    private static final URI SEND_ENDPOINT = URI.create("https://gmail.googleapis.com/gmail/v1/users/me/messages/send");
    private static final Pattern MAILBOX = Pattern.compile("[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9.-]+");
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final ObjectMapper json;
    private final HttpClient client;
    private final String sender;
    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private AccessToken cached;

    @Autowired
    GmailApiMail(ObjectMapper json,
                 @Value("${app.identity.gmail-from:}") String sender,
                 @Value("${app.identity.gmail-client-id:}") String clientId,
                 @Value("${app.identity.gmail-client-secret:}") String clientSecret,
                 @Value("${app.identity.gmail-refresh-token:}") String refreshToken) {
        this(json, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build(),
                sender, clientId, clientSecret, refreshToken);
    }

    GmailApiMail(ObjectMapper json, HttpClient client, String sender, String clientId, String clientSecret,
                 String refreshToken) {
        this.json = json;
        this.client = client;
        this.sender = sender.strip();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
    }

    boolean configured() {
        return !sender.isBlank() && !clientId.isBlank() && !clientSecret.isBlank() && !refreshToken.isBlank();
    }

    void validateConfiguration(boolean required) {
        boolean supplied = !sender.isBlank() || !clientId.isBlank() || !clientSecret.isBlank() || !refreshToken.isBlank();
        if ((required || supplied) && !configured()) {
            throw new IllegalArgumentException("Gmail requires AUTH_GMAIL_FROM, AUTH_GMAIL_CLIENT_ID, "
                    + "AUTH_GMAIL_CLIENT_SECRET and AUTH_GMAIL_REFRESH_TOKEN");
        }
        if (configured() && !MAILBOX.matcher(sender).matches()) {
            throw new IllegalArgumentException("AUTH_GMAIL_FROM must be a sender email address");
        }
    }

    int send(String recipient, String subject, String text) throws IOException, InterruptedException {
        String body = json.writeValueAsString(Map.of("raw", encodeMessage(recipient, subject, text)));
        AccessToken token = accessToken();
        int status = send(body, token.value());
        if (status != 401) return status;
        invalidate(token);
        return send(body, accessToken().value());
    }

    private int send(String body, String token) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(SEND_ENDPOINT).timeout(TIMEOUT)
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private synchronized AccessToken accessToken() throws IOException, InterruptedException {
        Instant now = Instant.now();
        if (cached != null && now.isBefore(cached.refreshAt())) return cached;

        String form = "grant_type=refresh_token&client_id=" + encode(clientId)
                + "&client_secret=" + encode(clientSecret) + "&refresh_token=" + encode(refreshToken);
        HttpRequest request = HttpRequest.newBuilder(OAUTH_ENDPOINT).timeout(TIMEOUT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new TokenRefreshException(response.statusCode());
        var data = json.readTree(response.body());
        String value = data.path("access_token").asText("");
        long seconds = data.path("expires_in").asLong();
        if (value.isBlank() || seconds < 1) throw new IOException("Invalid Gmail OAuth response");
        cached = new AccessToken(value, now.plusSeconds(seconds - Math.min(60, seconds / 2)));
        return cached;
    }

    private synchronized void invalidate(AccessToken token) {
        if (cached == token) cached = null;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, UTF_8);
    }

    String encodeMessage(String recipient, String subject, String text) {
        if (!MAILBOX.matcher(recipient).matches()) throw new IllegalArgumentException("Invalid Gmail recipient");
        var headers = new StringBuilder()
                .append("From: Clarune <").append(sender).append(">\r\n")
                .append("To: <").append(recipient).append(">\r\n")
                .append("Date: ").append(DateTimeFormatter.RFC_1123_DATE_TIME.format(Instant.now().atOffset(ZoneOffset.UTC)))
                .append("\r\nSubject:");
        // One encoded-word per small group keeps each UTF-8 encoded header within RFC 2047 limits.
        var part = new StringBuilder();
        for (int cp : subject.codePoints().toArray()) {
            String character = Character.toString(cp);
            if ((part.toString() + character).getBytes(UTF_8).length > 42) {
                appendSubjectPart(headers, part.toString());
                part.setLength(0);
            }
            part.append(character);
        }
        appendSubjectPart(headers, part.toString());
        String mime = headers + "\r\nMIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: base64\r\n\r\n"
                + Base64.getMimeEncoder().encodeToString(text.getBytes(UTF_8)) + "\r\n";
        return Base64.getUrlEncoder().withoutPadding().encodeToString(mime.getBytes(UTF_8));
    }

    private static void appendSubjectPart(StringBuilder headers, String part) {
        headers.append("\r\n =?UTF-8?B?").append(Base64.getEncoder().encodeToString(part.getBytes(UTF_8))).append("?=");
    }

    private record AccessToken(String value, Instant refreshAt) {}

    static final class TokenRefreshException extends IOException {
        private final int status;

        TokenRefreshException(int status) {
            super("Google OAuth token refresh rejected");
            this.status = status;
        }

        int status() { return status; }
    }
}
