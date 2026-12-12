package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AbstractEmailCheckTest {
    private static final String EMAIL = "person+demo@gmail.com";
    private final HttpClient http = mock(HttpClient.class);

    @ParameterizedTest
    @CsvSource({
            "undeliverable, invalid_mailbox, true",
            "undeliverable, full_mailbox, false",
            "undeliverable, dns_record_not_found, false",
            "undeliverable, unavailable_server, false",
            "unknown, invalid_mailbox, false",
            "deliverable, valid_email, false"
    })
    void rejectsOnlyDefiniteInactiveMailbox(String status, String detail, boolean rejects) throws Exception {
        reply(200, """
                {"email_address":"%s","email_deliverability":{"status":"%s","status_detail":"%s"}}
                """.formatted(EMAIL, status, detail));

        assertThat(check("test+key").isInactiveMailbox(EMAIL)).isEqualTo(rejects);
        var request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(), any());
        assertThat(request.getValue().uri().getRawQuery())
                .contains("api_key=test%2Bkey", "email=person%2Bdemo%40gmail.com", "fields=email_deliverability");
    }

    @Test
    void missingKeySkipsProvider() {
        assertThat(check("").isInactiveMailbox(EMAIL)).isFalse();
        verifyNoInteractions(http);
    }

    @Test
    void timeoutAndRapidRetryKeepRegistrationAvailable() throws Exception {
        when(http.send(any(), any())).thenThrow(new HttpTimeoutException("timeout"));
        var check = check("test");
        assertThat(check.isInactiveMailbox(EMAIL)).isFalse();
        assertThat(check.isInactiveMailbox("second@gmail.com")).isFalse();
        verify(http).send(any(), any());
    }

    @Test
    void quotaErrorKeepsRegistrationAvailable() throws Exception {
        reply(429, "{}");
        assertThat(check("test").isInactiveMailbox(EMAIL)).isFalse();
    }

    @Test
    void invalidPayloadKeepsRegistrationAvailable() throws Exception {
        reply(200, "not JSON");
        assertThat(check("test").isInactiveMailbox(EMAIL)).isFalse();
    }

    @Test
    void rejectsOnlyTheAddressThatWasChecked() throws Exception {
        reply(200, """
                {"email_address":"other@gmail.com","email_deliverability":{"status":"undeliverable","status_detail":"invalid_mailbox"}}
                """);
        assertThat(check("test").isInactiveMailbox(EMAIL)).isFalse();
    }

    private AbstractEmailCheck check(String key) {
        return new AbstractEmailCheck(new ObjectMapper(), http, URI.create("https://emailreputation.abstractapi.com/v1/"), key);
    }

    @SuppressWarnings("unchecked")
    private void reply(int status, String body) throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        when(http.<String>send(any(), any())).thenReturn(response);
    }
}
