package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdentityMailTest {
    private static final String URL = "https://clarune.example.test";
    private static final String RECIPIENT = "recipient@example.test";

    @Test
    void brevoUsesItsOwnKeyAndStructuredSender() throws Exception {
        var mail = new IdentityMail(new ObjectMapper(), null, URL, "brevo",
                "unused-resend-key", "unused@example.test", "test-brevo-key", "sender@example.test", true);
        try {
            String text = "Xác minh <an toàn>: " + URL + "/#verify-email=synthetic";
            var request = mail.mailRequest(RECIPIENT, "Xác minh tài khoản", text);
            assertThat(request.uri().toString()).isEqualTo("https://api.brevo.com/v3/smtp/email");
            assertThat(request.headers().firstValue("api-key")).hasValue("test-brevo-key");
            assertThat(request.headers().firstValue("Authorization")).isEmpty();
            var body = mail.messageBody(RECIPIENT, "Xác minh tài khoản", text);
            assertThat(body).containsEntry("sender", Map.of("name", "Clarune", "email", "sender@example.test"))
                    .containsEntry("to", List.of(Map.of("email", RECIPIENT))).containsEntry("textContent", text)
                    .doesNotContainKey("from");
            assertThat(body.get("htmlContent").toString()).contains("&lt;an toàn&gt;")
                    .contains("href=\"" + URL + "/#verify-email=synthetic\"");
        } finally {
            mail.stop();
        }
    }

    @Test
    void resendRetainsItsEndpointAndPayloadWhenSelected() throws Exception {
        var mail = new IdentityMail(new ObjectMapper(), null, URL, "resend",
                "test-resend-key", "Clarune <sender@example.test>", "unused-brevo-key", "", true);
        try {
            var request = mail.mailRequest(RECIPIENT, "Đặt lại mật khẩu", "Nội dung");
            assertThat(request.uri().toString()).isEqualTo("https://api.resend.com/emails");
            assertThat(request.headers().firstValue("Authorization")).hasValue("Bearer test-resend-key");
            assertThat(request.headers().firstValue("api-key")).isEmpty();
            assertThat(mail.messageBody(RECIPIENT, "Đặt lại mật khẩu", "Nội dung"))
                    .containsExactlyInAnyOrderEntriesOf(Map.of("from", "Clarune <sender@example.test>",
                            "to", List.of(RECIPIENT), "subject", "Đặt lại mật khẩu", "text", "Nội dung"));
        } finally {
            mail.stop();
        }
    }

    @Test
    void requiringBrevoDoesNotAcceptResendCredentials() {
        assertThatThrownBy(() -> new IdentityMail(new ObjectMapper(), null, URL, "brevo",
                "test-resend-key", "sender@example.test", "", "", true))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("AUTH_BREVO_API_KEY");
    }
}
