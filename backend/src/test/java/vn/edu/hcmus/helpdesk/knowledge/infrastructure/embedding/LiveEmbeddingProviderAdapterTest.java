package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LiveEmbeddingProviderAdapterTest {
    private static final String BASE_URL = "https://generativelanguage.googleapis.com";
    private static final String MODEL = "gemini-embedding-2";
    private static final String ENDPOINT = BASE_URL + "/v1beta/models/" + MODEL + ":embedContent";
    private static final String API_KEY = "test-key";
    private static final String TEXT = "TV không lên nguồn";

    private final RestClient.Builder client = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer gemini = MockRestServiceServer.bindTo(client).build();
    private final LiveEmbeddingProviderAdapter adapter = new LiveEmbeddingProviderAdapter(client.build(), MODEL, API_KEY);

    @AfterEach
    void verifyGeminiRequests() {
        gemini.verify();
    }

    @Test
    void sendsTheConfiguredRequestAndReturns768Components() {
        gemini.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", API_KEY))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "content": {"parts": [{"text": "TV không lên nguồn"}]},
                          "output_dimensionality": 768
                        }
                        """, true))
                .andRespond(withSuccess(vectorWithFirstValue("1"), MediaType.APPLICATION_JSON));

        var result = adapter.embed(TEXT);
        assertThat(result.model()).isEqualTo(MODEL);
        assertThat(result.dimension()).isEqualTo(768);
        assertThat(result.vector()).hasSize(768);
        assertThat(result.vector()[0]).isEqualTo(1f);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"embedding\":{\"values\":[1]}}", "not JSON", ""})
    void rejectsMissingWrongLengthOrMalformedResponses(String response) {
        gemini.expect(requestTo(ENDPOINT)).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
        assertFailure(ErrorCode.AI_PROVIDER_ERROR, HttpStatus.BAD_GATEWAY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "null", "\"0.3\"", "1e100"})
    void rejectsZeroVectorsOrInvalidComponents(String component) {
        gemini.expect(requestTo(ENDPOINT))
                .andRespond(withSuccess(vectorWithFirstValue(component), MediaType.APPLICATION_JSON));
        assertFailure(ErrorCode.AI_PROVIDER_ERROR, HttpStatus.BAD_GATEWAY);
    }

    @Test
    void mapsQuotaErrorsWithoutExposingProviderDetails() {
        var response = withStatus(HttpStatus.TOO_MANY_REQUESTS).body("private provider details");
        gemini.expect(requestTo(ENDPOINT)).andRespond(response);

        assertThatExceptionOfType(AppException.class)
                .isThrownBy(() -> adapter.embed(TEXT))
                .satisfies(error -> {
                    assertThat(error.getErrorCode()).isEqualTo(ErrorCode.AI_RATE_LIMITED);
                    assertThat(error.getHttpStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
                    assertThat(error).hasMessageNotContaining("private provider details");
                });
    }

    @Test
    void mapsProviderFailuresAndTimeouts() {
        gemini.expect(requestTo(ENDPOINT)).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        gemini.expect(requestTo(ENDPOINT)).andRespond(request -> {
            throw new SocketTimeoutException("simulated network timeout");
        });
        assertFailure(ErrorCode.AI_PROVIDER_ERROR, HttpStatus.BAD_GATEWAY);
        assertFailure(ErrorCode.AI_PROVIDER_TIMEOUT, HttpStatus.GATEWAY_TIMEOUT);
    }

    @Test
    void rejectsBlankTextBeforeSendingARequest() {
        assertThatExceptionOfType(AppException.class)
                .isThrownBy(() -> adapter.embed("  "))
                .satisfies(error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }

    private void assertFailure(ErrorCode code, HttpStatus status) {
        assertThatExceptionOfType(AppException.class)
                .isThrownBy(() -> adapter.embed(TEXT))
                .satisfies(error -> {
                    assertThat(error.getErrorCode()).isEqualTo(code);
                    assertThat(error.getHttpStatus()).isEqualTo(status);
                });
    }

    private String vectorWithFirstValue(String component) {
        return "{\"embedding\":{\"values\":[" + component + ",0".repeat(767) + "]}}";
    }

    @Test
    void embedBatchSplitsRequestsAtOneHundredAndValidatesAllVectors() throws Exception {
        String batchEndpoint = BASE_URL + "/v1beta/models/" + MODEL + ":batchEmbedContents";
        String oneVec = "{\"values\":[1" + ",0".repeat(767) + "]}";
        String firstBody = "{\"embeddings\":[" + String.join(",", java.util.Collections.nCopies(100, oneVec)) + "]}";
        String secondBody = "{\"embeddings\":[" + oneVec + "]}";
        gemini.expect(requestTo(batchEndpoint)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(firstBody, MediaType.APPLICATION_JSON));
        gemini.expect(requestTo(batchEndpoint)).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(secondBody, MediaType.APPLICATION_JSON));

        var inputs = java.util.Collections.nCopies(101, TEXT);
        var results = adapter.embedBatch(inputs);
        assertThat(results).hasSize(101).allSatisfy(r -> {
            assertThat(r.model()).isEqualTo(MODEL);
            assertThat(r.dimension()).isEqualTo(768);
            assertThat(r.vector()[0]).isEqualTo(1f);
        });
    }

    @Test
    void embedBatchRejectsMismatchedCountAndMapsQuotaErrors() {
        String batchEndpoint = BASE_URL + "/v1beta/models/" + MODEL + ":batchEmbedContents";
        gemini.expect(requestTo(batchEndpoint)).andRespond(withSuccess("{\"embeddings\":[]}", MediaType.APPLICATION_JSON));
        gemini.expect(requestTo(batchEndpoint)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertThatExceptionOfType(AppException.class)
                .isThrownBy(() -> adapter.embedBatch(java.util.List.of(TEXT)))
                .satisfies(error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.AI_PROVIDER_ERROR));

        assertThatExceptionOfType(AppException.class)
                .isThrownBy(() -> adapter.embedBatch(java.util.List.of(TEXT)))
                .satisfies(error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.AI_RATE_LIMITED));
    }
}
