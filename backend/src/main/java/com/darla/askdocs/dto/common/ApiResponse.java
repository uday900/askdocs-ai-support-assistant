package com.darla.askdocs.dto.common;

import com.darla.askdocs.enums.ErrorCode;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Standard API response wrapper for all REST endpoints.
 *
 * <p>Usage examples:
 * <pre>
 *   // Success with data
 *   return ResponseEntity.ok(ApiResponse.success(userDto));
 *
 *   // Success with message only
 *   return ResponseEntity.ok(ApiResponse.success("User deleted successfully"));
 *
 *   // Error
 *   return ResponseEntity.status(HttpStatus.NOT_FOUND)
 *            .body(ApiResponse.error("USER_NOT_FOUND", "User not found with id: " + id));
 * </pre>
 *
 * @param <T> the type of the response payload
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    /** Indicates whether the request was processed successfully. */
    private final boolean success;

    /** The actual response payload. Null on error responses. */
    private final T data;

    /** Human-readable message describing the result.*/
    private final String message;

    /** Error details. Null on success responses.*/
    private final ApiError error;

    /** ISO-8601 timestamp of when the response was generated (UTC).*/
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private final Instant timestamp;

    /** Success response with data. */
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /** Success response with message. */
    public static <T> ApiResponse<T> success(String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    /** Success response with data and message. */
    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    /** Error response with error code and detail message. */
    public static <T> ApiResponse<T> error(ErrorCode errorCode, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .error(ApiError.of(errorCode, message))
                .timestamp(Instant.now())
                .build();
    }

    /** Error response from a pre-built ApiError object. */
    public static <T> ApiResponse<T> error(ApiError apiError, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .error(apiError)
                .timestamp(Instant.now())
                .build();
    }

}
