package vn.edu.hcmus.helpdesk.common.error;

/**
 * Canonical Error Codes across all 4 modules & Workflow (Template 2 Sections 2.4 & 5.2).
 */
public enum ErrorCode {
    // Validation and Knowledge errors (400/413/415, or ingestion failureCode)
    VALIDATION_FAILED,
    MALFORMED_JSON,
    INVALID_REQUEST,
    UNSUPPORTED_SCANNED_PDF,
    OCR_NO_TEXT,
    OCR_PAGE_LIMIT_EXCEEDED,
    OCR_FAILED,
    UNSUPPORTED_FILE_TYPE,
    FILE_TOO_LARGE,

    // 401 Unauthorized / 403 Forbidden / 423 Locked
    UNAUTHORIZED,
    INVALID_CREDENTIALS,
    TOKEN_EXPIRED,
    REFRESH_TOKEN_REVOKED,
    FORBIDDEN,
    ACCOUNT_DISABLED,
    ACCOUNT_LOCKED,

    // 404 Not Found / 405 / 415
    RESOURCE_NOT_FOUND,
    METHOD_NOT_ALLOWED,
    UNSUPPORTED_MEDIA_TYPE,

    // 409 Conflict (Concurrency, State Machine, Idempotency)
    CONFLICT,
    EMAIL_ALREADY_EXISTS,
    TICKET_VERSION_CONFLICT,
    TICKET_ALREADY_CLAIMED,
    INVALID_TICKET_TRANSITION,
    SUGGESTION_NOT_APPLICABLE,
    DOCUMENT_NOT_READY,
    INGESTION_ATTEMPTS_EXHAUSTED,

    // 429 / 5xx AI & System Errors
    AUTH_RATE_LIMITED,
    AI_RATE_LIMITED,
    AI_PROVIDER_ERROR,
    AI_PROVIDER_TIMEOUT,
    INTERNAL_SERVER_ERROR
}
