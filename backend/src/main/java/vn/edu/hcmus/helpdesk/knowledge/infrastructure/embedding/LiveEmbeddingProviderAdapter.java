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
import java.util.List;
import java.util.Map;

/** Embeds text through Gemini's embedContent endpoint in live mode. */
public final class LiveEmbeddingProviderAdapter implements EmbeddingProvider {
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

        var request = Map.of(
                "content", Map.of("parts", List.of(Map.of("text", text))),
                "output_dimensionality", DIMENSION);

        JsonNode response;
        try {
            response = client.post()
                    .uri("/v1beta/models/{model}:embedContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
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
            throw exception.getMostSpecificCause() instanceof SocketTimeoutException
                    ? providerTimeout() : providerError();
        } catch (RestClientException exception) {
            throw providerError();
        }

        return new EmbeddingResult(model, DIMENSION, validatedVector(response));
    }

    /** Validates that Gemini returned a finite, nonzero pgvector-compatible vector. */
    private static float[] validatedVector(JsonNode response) {
        if (response == null) {
            throw providerError();
        }
        JsonNode values = response.path("embedding").path("values");
        if (!values.isArray() || values.size() != DIMENSION) {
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
