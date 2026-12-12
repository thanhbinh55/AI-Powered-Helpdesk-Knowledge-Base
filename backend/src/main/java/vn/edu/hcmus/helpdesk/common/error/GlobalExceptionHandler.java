package vn.edu.hcmus.helpdesk.common.error;

import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.connector.ClientAbortException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ErrorEnvelope> handleAppException(AppException ex, WebRequest request) {
        String requestId = getOrCreateRequestId(request);
        ErrorEnvelope envelope = ErrorEnvelope.of(ex.getErrorCode(), ex.getMessage(), requestId, ex.getDetails());
        var response = ResponseEntity.status(ex.getHttpStatus());
        if (ex.getErrorCode() == ErrorCode.AUTH_RATE_LIMITED) {
            response.header(HttpHeaders.RETRY_AFTER, ex.getDetails().get("retryAfterSeconds").toString());
        }
        return response.body(envelope);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ErrorEnvelope> handleOptimisticLock(Exception ex, WebRequest request) {
        String requestId = getOrCreateRequestId(request);
        ErrorEnvelope envelope = ErrorEnvelope.of(
                ErrorCode.TICKET_VERSION_CONFLICT,
                "Dữ liệu đã được cập nhật bởi thao tác khác. Vui lòng tải lại dữ liệu mới nhất.",
                requestId
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(envelope);
    }

    @Override
    @Nullable
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String requestId = getOrCreateRequestId(request);
        ErrorEnvelope envelope = ErrorEnvelope.of(
                ErrorCode.FILE_TOO_LARGE,
                "Kích thước tệp vượt quá giới hạn tối đa 10 MiB",
                requestId
        );
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).headers(headers).body(envelope);
    }

    @Override
    @Nullable
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String requestId = getOrCreateRequestId(request);
        ErrorEnvelope envelope = switch (ex) {
            case MethodArgumentNotValidException validation -> validationError(validation, requestId);
            case HttpMessageNotReadableException ignored -> ErrorEnvelope.of(
                    ErrorCode.MALFORMED_JSON, "Định dạng JSON yêu cầu không hợp lệ hoặc thiếu body", requestId);
            case HttpRequestMethodNotSupportedException method -> ErrorEnvelope.of(
                    ErrorCode.METHOD_NOT_ALLOWED,
                    "Phương thức HTTP " + method.getMethod() + " không được hỗ trợ cho endpoint này", requestId);
            default -> switch (status.value()) {
                case 400 -> ErrorEnvelope.of(
                        ErrorCode.VALIDATION_FAILED, "Dữ liệu yêu cầu không hợp lệ", requestId);
                case 404 -> ErrorEnvelope.of(
                        ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài nguyên", requestId);
                case 413 -> ErrorEnvelope.of(
                        ErrorCode.FILE_TOO_LARGE, "Kích thước tệp vượt quá giới hạn tối đa 10 MiB", requestId);
                case 415 -> ErrorEnvelope.of(
                        ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Định dạng nội dung không được hỗ trợ", requestId);
                default -> status.is4xxClientError()
                        ? ErrorEnvelope.of(ErrorCode.INVALID_REQUEST, "Yêu cầu không hợp lệ", requestId)
                        : internalError(requestId);
            };
        };
        return super.handleExceptionInternal(ex, envelope, headers, status, request);
    }

    // The servlet output stream is unusable. A second JSON response would fail again.
    @ExceptionHandler({AsyncRequestNotUsableException.class, ClientAbortException.class})
    public void handleClosedResponse(Exception ex, HttpServletResponse response) {
        log.debug("Response stream closed ({})", ex.getClass().getSimpleName());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorEnvelope> handleGeneral(Exception ex, WebRequest request) {
        String requestId = getOrCreateRequestId(request);
        log.error("Unhandled exception [requestId={}]", requestId, ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(internalError(requestId));
    }

    private ErrorEnvelope validationError(MethodArgumentNotValidException ex, String requestId) {
        Map<String, Object> details = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            details.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ErrorEnvelope.of(
                ErrorCode.VALIDATION_FAILED, "Dữ liệu yêu cầu không hợp lệ", requestId, details);
    }

    private ErrorEnvelope internalError(String requestId) {
        return ErrorEnvelope.of(ErrorCode.INTERNAL_SERVER_ERROR, "Đã xảy ra lỗi máy chủ nội bộ", requestId);
    }

    private String getOrCreateRequestId(WebRequest request) {
        String reqId = request.getHeader("X-Request-Id");
        return (reqId != null && !reqId.isBlank()) ? reqId : UUID.randomUUID().toString();
    }
}
