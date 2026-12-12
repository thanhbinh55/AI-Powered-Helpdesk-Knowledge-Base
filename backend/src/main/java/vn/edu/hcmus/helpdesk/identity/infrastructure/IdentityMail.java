package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class IdentityMail {
    private enum Provider {
        RESEND("https://api.resend.com/emails", "Authorization", "AUTH_MAIL_API_KEY", "AUTH_MAIL_FROM"),
        BREVO("https://api.brevo.com/v3/smtp/email", "api-key", "AUTH_BREVO_API_KEY", "AUTH_BREVO_FROM"),
        GMAIL(null, null, "AUTH_GMAIL_REFRESH_TOKEN", "AUTH_GMAIL_FROM");

        private final URI endpoint;
        private final String keyHeader;
        private final String keyVariable;
        private final String senderVariable;

        Provider(String endpoint, String keyHeader, String keyVariable, String senderVariable) {
            this.endpoint = endpoint == null ? null : URI.create(endpoint);
            this.keyHeader = keyHeader;
            this.keyVariable = keyVariable;
            this.senderVariable = senderVariable;
        }

        static Provider select(String value) {
            try {
                return valueOf(value.strip().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("AUTH_MAIL_PROVIDER must be resend, brevo or gmail");
            }
        }
    }

    private final Provider provider;
    private final GmailApiMail gmail;
    private final String base;
    private final String apiKey;
    private final String sender;
    private final ObjectMapper json;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(
            1, 2, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(128));

    public IdentityMail(ObjectMapper json, GmailApiMail gmail,
                        @Value("${app.identity.public-url:}") String base,
                        @Value("${app.identity.mail-provider:resend}") String provider,
                        @Value("${app.identity.mail-api-key:}") String resendKey,
                        @Value("${app.identity.mail-from:}") String resendSender,
                        @Value("${app.identity.brevo-api-key:}") String brevoKey,
                        @Value("${app.identity.brevo-from:}") String brevoSender,
                        @Value("${app.identity.mail-required:false}") boolean required) {
        this.json = json;
        this.gmail = gmail;
        this.provider = Provider.select(provider);
        this.apiKey = this.provider == Provider.BREVO ? brevoKey : resendKey;
        this.sender = this.provider == Provider.BREVO ? brevoSender.strip() : resendSender;
        URI uri = base.isBlank() ? null : URI.create(base);
        if (uri != null && (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null)) {
            throw new IllegalArgumentException("AUTH_PUBLIC_URL must be a configured HTTPS URL");
        }
        if (this.provider == Provider.GMAIL) gmail.validateConfiguration(required);
        if (required && !configured()) {
            throw new IllegalArgumentException(this.provider.keyVariable + " is required");
        }
        if (configured() && (uri == null || (this.provider != Provider.GMAIL && sender.isBlank()))) {
            throw new IllegalArgumentException("AUTH_PUBLIC_URL and " + this.provider.senderVariable
                    + " are required when mail is enabled");
        }
        if (configured() && this.provider == Provider.BREVO && !sender.matches("[^\\s<>@]+@[^\\s<>@]+")) {
            throw new IllegalArgumentException("AUTH_BREVO_FROM must be a sender email address");
        }
        this.base = base.replaceAll("/+$", "");
    }

    public boolean configured() {
        return provider == Provider.GMAIL ? gmail.configured() : !apiKey.isBlank();
    }

    public void verification(String email, String token) {
        afterCommit(email, "Xác minh tài khoản Clarune",
                "Mở liên kết và đặt mật khẩu để hoàn tất đăng ký: " + base + "/#verify-email=" + token);
    }

    public void reset(String email, String token) {
        afterCommit(email, "Đặt lại mật khẩu Clarune",
                "Mở liên kết để đặt mật khẩu mới: " + base + "/#reset-password=" + token);
    }

    public void changed(String email) {
        afterCommit(email, "Mật khẩu Clarune đã được thay đổi",
                "Mật khẩu Clarune của bạn vừa được thay đổi. Nếu bạn không thực hiện, hãy liên hệ bộ phận hỗ trợ.");
    }

    private void afterCommit(String email, String subject, String text) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    executor.execute(() -> send(email, subject, text));
                } catch (RejectedExecutionException ex) {
                    log.warn("Identity mail queue unavailable");
                }
            }
        });
    }

    Map<String, Object> messageBody(String email, String subject, String text) {
        if (provider == Provider.BREVO) {
            return Map.of("sender", Map.of("name", "Clarune", "email", sender),
                    "to", List.of(Map.of("email", email)), "subject", subject, "textContent", text,
                    "htmlContent", htmlBody(text));
        }
        return Map.of("from", sender, "to", List.of(email), "subject", subject, "text", text);
    }

    private String htmlBody(String text) {
        int linkStart = text.indexOf(base + "/#");
        if (linkStart < 0) return "<p>" + HtmlUtils.htmlEscape(text, "UTF-8") + "</p>";
        String beforeLink = HtmlUtils.htmlEscape(text.substring(0, linkStart), "UTF-8");
        String link = HtmlUtils.htmlEscape(text.substring(linkStart), "UTF-8");
        return "<p>" + beforeLink + "<a href=\"" + link + "\">Mở liên kết Clarune</a></p>";
    }

    HttpRequest mailRequest(String email, String subject, String text) throws JsonProcessingException {
        String credential = provider == Provider.RESEND ? "Bearer " + apiKey : apiKey;
        return HttpRequest.newBuilder(provider.endpoint)
                .timeout(Duration.ofSeconds(10))
                .header(provider.keyHeader, credential)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(messageBody(email, subject, text))))
                .build();
    }

    private void send(String email, String subject, String text) {
        try {
            int status = provider == Provider.GMAIL ? gmail.send(email, subject, text)
                    : client.send(mailRequest(email, subject, text), HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) {
                log.warn("Identity mail delivery rejected provider={} status={}", provider, status);
            } else {
                log.info("Identity mail accepted provider={} status={}", provider, status);
            }
        } catch (GmailApiMail.TokenRefreshException ex) {
            log.warn("Identity mail Google OAuth token refresh rejected status={}", ex.status());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.warn("Identity mail delivery failed provider={} type={}", provider, ex.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }
}
