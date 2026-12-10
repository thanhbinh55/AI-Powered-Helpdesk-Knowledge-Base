package vn.edu.hcmus.helpdesk.knowledge.infrastructure.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingProvider;
import vn.edu.hcmus.helpdesk.knowledge.port.EmbeddingResult;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Embeds text through Gemini's embedContent and batchEmbedContents endpoints in live mode. */
public final class LiveEmbeddingProviderAdapter implements EmbeddingProvider, BatchEmbeddingCapable {
    static final int MAX_BATCH_SIZE = 100;

    private final RestClient client;
    private final String model;
    private final String apiKey;

    LiveEmbeddingProviderAdapter(RestClient client, String model, String apiKey) {
        if (apiKey.isBlank()) {
            throw new IllegalArgumentException("GEMINI_API_KEY is required when AI_MODE=live");
        }
        if (!model.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("AI_EMBEDDING_MODEL must be a Gemini model ID");
        }
        this.client = client;
        this.model = model;
        this.apiKey = apiKey;
    }

    @Override
    public EmbeddingResult embed(String text) {
        if (text == null || text.isBlank()) {
            throw AppException.badRequest(ErrorCode.INVALID_REQUEST, "Văn bản embedding không được để trống");
        }
        var request = singleRequest(text);
        JsonNode response = postJson("/v1beta/models/{model}:embedContent", request);
        if (response == null) {
            throw providerError();
        }
        return new EmbeddingResult(model, DIMENSION, validatedVector(response.path("embedding").path("values")));
    }

    @Override
    public List<EmbeddingResult> embedBatch(List<String> texts) throws InterruptedException {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        for (String text : texts) {
            if (text == null || text.isBlank()) {
                throw AppException.badRequest(ErrorCode.INVALID_REQUEST, "Văn bản embedding không được để trống");
            }
        }
        List<EmbeddingResult> results = new ArrayList<>(texts.size());
        String modelPath = "models/" + model;
        for (int start = 0; start < texts.size(); start += MAX_BATCH_SIZE) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            List<String> slice = texts.subList(start, Math.min(texts.size(), start + MAX_BATCH_SIZE));
            List<Map<String, Object>> requests = slice.stream()
                    .map(text -> Map.<String, Object>of(
                            "model", modelPath,
                            "content", Map.of("parts", List.of(Map.of("text", text))),
                            "output_dimensionality", DIMENSION))
                    .toList();
            JsonNode response = postJson("/v1beta/models/{model}:batchEmbedContents", Map.of("requests", requests));
            if (response == null) {
                throw providerError();
            }
            JsonNode embeddings = response.path("embeddings");
            if (!embeddings.isArray() || embeddings.size() != slice.size()) {
                throw providerError();
            }
            for (int i = 0; i < slice.size(); i++) {
                float[] vector = validatedVector(embeddings.get(i).path("values"));
                results.add(new EmbeddingResult(model, DIMENSION, vector));
            }
        }
        return results;
    }

    private Map<String, Object> singleRequest(String text) {
        return Map.of(
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "output_dimensionality", DIMENSION);
    }

    private JsonNode postJson(String uri, Object requestBody) {
        try {
            return client.post()
                    .uri(uri, model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw switch (exception.getStatusCode().value()) {
                case 429 -> new AppException(ErrorCode.AI_RATE_LIMITED,
                        "Dịch vụ embedding đã đạt giới hạn yêu cầu", HttpStatus.TOO_MANY_REQUESTS);
                case 408, 504 -> providerTimeout();
                default -> providerError();
            };
        } catch (ResourceAccessException exception) {
            Throwable cause = exception.getMostSpecificCause();
            throw (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException)
                    ? providerTimeout() : providerError();
        } catch (RestClientException exception) {
            throw providerError();
        }
    }

    /** Validates that Gemini returned a finite, nonzero pgvector-compatible vector. */
    private static float[] validatedVector(JsonNode values) {
        if (values == null || !values.isArray() || values.size() != DIMENSION) {
            throw providerError();
        }

        float[] vector = new float[DIMENSION];
        boolean nonzero = false;
        for (int i = 0; i < vector.length; i++) {
            JsonNode value = values.get(i);
            float component = value.floatValue();
            if (!value.isNumber() || !Float.isFinite(component)) {
                throw providerError();
            }
            vector[i] = component;
            nonzero |= component != 0f;
        }
        if (!nonzero) {
            throw providerError();
        }
        return vector;
    }

    private static AppException providerTimeout() {
        return new AppException(ErrorCode.AI_PROVIDER_TIMEOUT,
                "Dịch vụ embedding phản hồi quá thời hạn", HttpStatus.GATEWAY_TIMEOUT);
    }

    private static AppException providerError() {
        return new AppException(ErrorCode.AI_PROVIDER_ERROR,
                "Dịch vụ embedding không trả về kết quả hợp lệ", HttpStatus.BAD_GATEWAY);
    }
}
