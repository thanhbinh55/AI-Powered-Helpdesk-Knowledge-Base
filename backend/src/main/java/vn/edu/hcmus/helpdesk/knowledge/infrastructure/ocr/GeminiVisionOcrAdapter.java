package vn.edu.hcmus.helpdesk.knowledge.infrastructure.ocr;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import vn.edu.hcmus.helpdesk.knowledge.infrastructure.KnowledgeIngestionException;
import vn.edu.hcmus.helpdesk.knowledge.port.PdfOcrPort;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Calls Gemini Vision generateContent to transcribe scanned PDF pages into plain text. */
public final class GeminiVisionOcrAdapter implements PdfOcrPort {
    private static final String SYSTEM_PROMPT =
            "Bạn là bộ trích xuất OCR chính xác cho tài liệu kho tri thức. "
            + "Chỉ chép lại nguyên văn toàn bộ chữ nhìn thấy trên trang ảnh theo đúng thứ tự đọc, giữ nguyên dấu tiếng Việt. "
            + "Không tóm tắt, không giải thích, không thêm lời bình. Nếu trang trắng hoặc không có chữ đọc được, trả về chuỗi rỗng.";
    private static final String USER_PROMPT = "Trích xuất nguyên văn toàn bộ chữ trên trang tài liệu này.";

    private final RestClient client;
    private final String model;
    private final String apiKey;

    GeminiVisionOcrAdapter(RestClient client, String model, String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("GEMINI_API_KEY is required when KNOWLEDGE_OCR_MODE=gemini");
        }
        if (model == null || !model.matches("[a-zA-Z0-9._-]+")) {
            throw new IllegalArgumentException("AI_OCR_MODEL must be a valid Gemini model ID");
        }
        this.client = client;
        this.model = model;
        this.apiKey = apiKey;
    }

    @Override
    public Optional<String> extractText(byte[] pngBytes, int pageNumber) throws InterruptedException {
        if (pngBytes == null || pngBytes.length == 0) {
            return Optional.empty();
        }
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
        var requestBody = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(
                                Map.of("text", USER_PROMPT),
                                Map.of("inline_data", Map.of(
                                        "mime_type", "image/png",
                                        "data", Base64.getEncoder().encodeToString(pngBytes)))))),
                "generationConfig", Map.of("temperature", 0.0));

        JsonNode response = postGenerateContent(requestBody);
        if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
        if (response == null) {
            throw new KnowledgeIngestionException("OCR_FAILED", false);
        }
        JsonNode candidates = response.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            return Optional.empty();
        }
        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            return Optional.empty();
        }
        StringBuilder extracted = new StringBuilder();
        for (JsonNode part : parts) {
            String text = part.path("text").asText("");
            if (!text.isBlank()) {
                if (!extracted.isEmpty()) {
                    extracted.append('\n');
                }
                extracted.append(text.strip());
            }
        }
        String normalized = extracted.toString().strip();
        return normalized.isBlank() ? Optional.empty() : Optional.of(normalized);
    }

    private JsonNode postGenerateContent(Object requestBody) {
        try {
            return client.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw switch (exception.getStatusCode().value()) {
                case 429 -> new KnowledgeIngestionException("AI_RATE_LIMITED", false);
                case 408, 504 -> new KnowledgeIngestionException("AI_PROVIDER_TIMEOUT", false);
                default -> new KnowledgeIngestionException("OCR_FAILED", false);
            };
        } catch (ResourceAccessException exception) {
            Throwable cause = exception.getMostSpecificCause();
            String code = (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException)
                    ? "AI_PROVIDER_TIMEOUT" : "OCR_FAILED";
            throw new KnowledgeIngestionException(code, false);
        } catch (RestClientException exception) {
            throw new KnowledgeIngestionException("OCR_FAILED", false);
        }
    }
}
