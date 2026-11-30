package vn.edu.hcmus.helpdesk.common.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

@Getter
public class AppException extends RuntimeException {
    private final ErrorCode errorCode;
    private final HttpStatus httpStatus;
    private final Map<String, Object> details;

    public AppException(ErrorCode errorCode, String message, HttpStatus httpStatus) {
        this(errorCode, message, httpStatus, null);
    }

    public AppException(ErrorCode errorCode, String message, HttpStatus httpStatus, Map<String, Object> details) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
        this.details = details;
    }

    public static AppException badRequest(ErrorCode code, String message) {
        return new AppException(code, message, HttpStatus.BAD_REQUEST);
    }

    public static AppException unauthorized(ErrorCode code, String message) {
        return new AppException(code, message, HttpStatus.UNAUTHORIZED);
    }

    public static AppException forbidden(ErrorCode code, String message) {
        return new AppException(code, message, HttpStatus.FORBIDDEN);
    }

    public static AppException notFound(String message) {
        return new AppException(ErrorCode.RESOURCE_NOT_FOUND, message, HttpStatus.NOT_FOUND);
    }

    public static AppException conflict(ErrorCode code, String message) {
        return new AppException(code, message, HttpStatus.CONFLICT);
    }
}
