package vn.edu.hcmus.helpdesk.identity.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

import static vn.edu.hcmus.helpdesk.identity.infrastructure.AbstractEmailCheck.Problem.BUSY;
import static vn.edu.hcmus.helpdesk.identity.infrastructure.AbstractEmailCheck.Problem.NONE;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AbstractEmailCheckTest {
    private static final String EMAIL = "person+demo@gmail.com";
    private final HttpClient http = mock(HttpClient.class);

    @ParameterizedTest
    @CsvSource({
            "undeliverable, invalid_mailbox, INACTIVE_MAILBOX",
            "undeliverable, full_mailbox, NONE",
            "undeliverable, dns_record_not_found, MAIL_DOMAIN_UNAVAILABLE",
            "undeliverable, unavailable_server, NONE",
            "unknown, invalid_mailbox, NONE",
            "deliverable, valid_email, NONE"
    })
    void reportsMailboxAndDomainProblemsSeparately(String status, String detail, AbstractEmailCheck.Problem problem) throws Exception {
        reply(200, """
                {"email_address":"%s","email_deliverability":{"status":"%s","status_detail":"%s"}}
                """.formatted(EMAIL, status, detail));

        assertThat(check("test+key").check(EMAIL)).isEqualTo(problem);
        var request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http).send(request.capture(), any());
        assertThat(request.getValue().uri().getRawQuery())
                .contains("api_key=test%2Bkey", "email=person%2Bdemo%40gmail.com", "fields=email_deliverability");
    }

    @Test
    void missingKeySkipsProvider() {
        assertThat(check("").check(EMAIL)).isEqualTo(NONE);
        verifyNoInteractions(http);
    }

    @Test
    void timeoutFallsBackAndRapidRetryRespectsTheRateLimit() throws Exception {
        when(http.send(any(), any())).thenThrow(new HttpTimeoutException("timeout"));
        var check = check("test");
        assertThat(check.check(EMAIL)).isEqualTo(NONE);
        assertThat(check.check("second@gmail.com")).isEqualTo(BUSY);
        verify(http).send(any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void retriesConnectTimeoutWithinOneBudgetAndPreservesMailboxVerdict() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {"email_address":"%s","email_deliverability":{"status":"undeliverable","status_detail":"invalid_mailbox"}}
                """.formatted(EMAIL));
        when(http.<String>send(any(), any())).thenThrow(new HttpConnectTimeoutException("connect")).thenReturn(response);
        var checker = check("test");
        assertThat(checker.check(EMAIL)).isEqualTo(AbstractEmailCheck.Problem.INACTIVE_MAILBOX);
        assertThat(checker.check(EMAIL)).isEqualTo(BUSY);
        var requests = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(2)).send(requests.capture(), any());
        var attempts = requests.getAllValues();
        assertThat(attempts.get(1).uri()).isEqualTo(attempts.get(0).uri());
        assertThat(attempts.get(1).timeout().orElseThrow()).isLessThanOrEqualTo(Duration.ofMillis(8750));
    }

    @Test
    void repeatedConnectTimeoutFallsBackToEmailProofAfterOneRetry() throws Exception {
        when(http.send(any(), any())).thenThrow(new HttpConnectTimeoutException("connect"));
        assertThat(check("test").check(EMAIL)).isEqualTo(NONE);
        verify(http, times(2)).send(any(), any());
    }

    @Test
    void rateLimitAsksForRetryAndSkipsImmediateProviderCall() throws Exception {
        reply(429, "{}");
        var check = check("test");
        assertThat(check.check(EMAIL)).isEqualTo(BUSY);
        assertThat(check.check(EMAIL)).isEqualTo(BUSY);
        verify(http).send(any(), any());
    }

    @Test
    void quotaErrorKeepsRegistrationAvailable() throws Exception {
        reply(422, "{}");
        var check = check("test");
        assertThat(check.check(EMAIL)).isEqualTo(NONE);
        assertThat(check.check(EMAIL)).isEqualTo(NONE);
        verify(http).send(any(), any());
    }

    @Test
    void invalidPayloadKeepsRegistrationAvailable() throws Exception {
        reply(200, "not JSON");
        assertThat(check("test").check(EMAIL)).isEqualTo(NONE);
    }

    @Test
    void rejectsOnlyTheAddressThatWasChecked() throws Exception {
        reply(200, """
                {"email_address":"other@gmail.com","email_deliverability":{"status":"undeliverable","status_detail":"invalid_mailbox"}}
                """);
        assertThat(check("test").check(EMAIL)).isEqualTo(NONE);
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
