package com.darla.askdocs.dto.common;

import com.darla.askdocs.enums.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import org.springframework.validation.FieldError;

import java.util.List;
import java.util.Map;

/**
 * Structured error payload embedded in {@link ApiResponse} for non-2xx responses.
 *
 * <p>Example JSON output:
 * <pre>
 * {
 *   "code": "VALIDATION_FAILED",
 *   "message": "Request validation failed",
 *   "details": [
 *     { "field": "email", "message": "must be a well-formed email address", "rejectedValue": "bad-email" }
 *   ]
 * }
 * </pre>
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {

    /**
     * Machine-readable error code (e.g., VALIDATION_FAILED, USER_NOT_FOUND).
     * Clients should use this for programmatic handling.
     */
    private final ErrorCode code;

    /** Human-readable summary of the error.*/
    private final String messageDetail;

    /** Per-field validation errors. Present only for 400 validation failures.*/
    private final List<FieldError> details;

    /** Optional key-value metadata (e.g., retry-after, affected resource id).*/
    private final Map<String, Object> meta;

    public static ApiError of(ErrorCode code, String message) {
        return ApiError.builder()
                .code(code)
                .messageDetail(message)
                .build();
    }

    public static ApiError withFieldErrors(ErrorCode code, String message, List<FieldError> fieldErrors) {
        return ApiError.builder()
                .code(code)
                .messageDetail(message)
                .details(fieldErrors)
                .build();
    }

    public static ApiError withMeta(ErrorCode code, String message, Map<String, Object> meta) {
        return ApiError.builder()
                .code(code)
                .messageDetail(message)
                .meta(meta)
                .build();
    }
}
