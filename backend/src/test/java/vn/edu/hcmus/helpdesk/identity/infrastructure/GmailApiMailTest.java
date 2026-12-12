package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GmailApiMailTest {
    private static final String SENDER = "clarune@example.test";
    private static final String RECIPIENT = "recipient@example.test";

    @Test
    void sendsUsingGmailEndpointAndRefreshesOnceWhenTokenIsRejected() throws Exception {
        HttpClient http = mock(HttpClient.class);
        var firstToken = response(200, "{\"access_token\":\"first\",\"expires_in\":3600}");
        var unauthorized = response(401, null);
        var secondToken = response(200, "{\"access_token\":\"second\",\"expires_in\":3600}");
        var accepted = response(200, null);
        when(http.<String>send(any(), any())).thenReturn(firstToken, unauthorized, secondToken, accepted, accepted);
        var mail = new GmailApiMail(new ObjectMapper(), http, SENDER, "client-id", "secret", "refresh");

        assertThat(mail.send(RECIPIENT, "Xác minh tài khoản", "https://clarune.example.test/#verify-email=sample")).isEqualTo(200);
        assertThat(mail.send(RECIPIENT, "Đặt lại mật khẩu", "https://clarune.example.test/#reset-password=sample")).isEqualTo(200);

        var calls = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(5)).send(calls.capture(), any());
        List<HttpRequest> requests = calls.getAllValues();
        assertThat(requests).extracting(req -> req.uri().toString()).containsExactly(
                "https://oauth2.googleapis.com/token", "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
                "https://oauth2.googleapis.com/token", "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
                "https://gmail.googleapis.com/gmail/v1/users/me/messages/send");
        assertThat(requests.get(1).headers().firstValue("Authorization")).hasValue("Bearer first");
        assertThat(requests.get(3).headers().firstValue("Authorization")).hasValue("Bearer second");
        assertThat(requests.get(4).headers().firstValue("Authorization")).hasValue("Bearer second");
    }

    @Test
    void encodesVietnameseSubjectAndLinkAndRejectsUnexpectedAddressSyntax() {
        var mail = new GmailApiMail(new ObjectMapper(), mock(HttpClient.class), SENDER, "id", "secret", "refresh");
        String link = "Mở https://clarune.example.test/#reset-password=sample";
        String mime = new String(Base64.getUrlDecoder().decode(mail.encodeMessage(RECIPIENT, "Đặt lại mật khẩu", link)), UTF_8);
        assertThat(mime).contains("From: Clarune <" + SENDER + ">\r\n", "To: <" + RECIPIENT + ">\r\n",
                "=?UTF-8?B?" + Base64.getEncoder().encodeToString("Đặt lại mật khẩu".getBytes(UTF_8)) + "?=");
        assertThat(new String(Base64.getMimeDecoder().decode(mime.split("\r\n\r\n", 2)[1]), UTF_8)).isEqualTo(link);
        assertThatThrownBy(() -> mail.encodeMessage(RECIPIENT + "\r\nBcc: outside@example.test", "Subject", link))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void selectedGmailRejectsPartialCredentialsAndDoesNotFallBackToResend() {
        var gmail = new GmailApiMail(new ObjectMapper(), mock(HttpClient.class), SENDER, "id", "secret", "");
        assertThatThrownBy(() -> new IdentityMail(new ObjectMapper(), gmail, "https://clarune.example.test", "gmail",
                "resend-key", "sender@example.test", "", "", true))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("AUTH_GMAIL_REFRESH_TOKEN");
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> response(int status, String body) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        return response;
    }
}
