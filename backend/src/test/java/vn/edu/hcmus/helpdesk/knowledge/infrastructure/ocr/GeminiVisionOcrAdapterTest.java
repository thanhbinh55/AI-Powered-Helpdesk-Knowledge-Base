package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiVisionOcrAdapterTest {
    private static final String BASE_URL = "https://generativelanguage.googleapis.com";
    private static final String MODEL = "gemini-3.5-flash-lite";
    private static final String ENDPOINT = BASE_URL + "/v1beta/models/" + MODEL + ":generateContent";
    private static final String API_KEY = "test-ocr-key";
    private static final byte[] SAMPLE_PNG = "fake-png-bytes".getBytes(StandardCharsets.UTF_8);

    private final RestClient.Builder client = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer gemini = MockRestServiceServer.bindTo(client).build();
    private final GeminiVisionOcrAdapter adapter = new GeminiVisionOcrAdapter(client.build(), MODEL, API_KEY);

    @AfterEach
    void verifyRequests() {
        gemini.verify();
    }

    @Test
    void extractsVietnameseTextFromGeminiGenerateContentResponse() throws Exception {
        gemini.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", API_KEY))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  { "text": "Chính sách bảo hành TV" },
                                  { "text": "Thời hạn 24 tháng." }
                                ]
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        var result = adapter.extractText(SAMPLE_PNG, 1);
        assertThat(result).contains("Chính sách bảo hành TV\nThời hạn 24 tháng.");
    }

    @Test
    void returnsEmptyWhenCandidateTextIsBlank() throws Exception {
        gemini.expect(requestTo(ENDPOINT))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"   "}]}}]}
                        """, MediaType.APPLICATION_JSON));

        assertThat(adapter.extractText(SAMPLE_PNG, 1)).isEmpty();
    }

    @Test
    void mapsRateLimitToRetryableAiRateLimited() {
        gemini.expect(requestTo(ENDPOINT))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).body("quota exceeded private detail"));

        assertThatExceptionOfType(KnowledgeIngestionException.class)
                .isThrownBy(() -> adapter.extractText(SAMPLE_PNG, 1))
                .satisfies(ex -> {
                    assertThat(ex.code()).isEqualTo("AI_RATE_LIMITED");
                    assertThat(ex.permanent()).isFalse();
                });
    }

    @Test
    void mapsTimeoutToRetryableProviderTimeout() {
        gemini.expect(requestTo(ENDPOINT))
                .andRespond(req -> {
                    throw new SocketTimeoutException("read timed out");
                });

        assertThatExceptionOfType(KnowledgeIngestionException.class)
                .isThrownBy(() -> adapter.extractText(SAMPLE_PNG, 1))
                .satisfies(ex -> {
                    assertThat(ex.code()).isEqualTo("AI_PROVIDER_TIMEOUT");
                    assertThat(ex.permanent()).isFalse();
                });
    }

    @Test
    void mapsServerErrorsToRetryableOcrFailedWithoutLeakingDetails() {
        gemini.expect(requestTo(ENDPOINT))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).body("secret backend stack"));

        assertThatExceptionOfType(KnowledgeIngestionException.class)
                .isThrownBy(() -> adapter.extractText(SAMPLE_PNG, 1))
                .satisfies(ex -> {
                    assertThat(ex.code()).isEqualTo("OCR_FAILED");
                    assertThat(ex.permanent()).isFalse();
                    assertThat(ex.getMessage()).doesNotContain("secret");
                });
    }
}
