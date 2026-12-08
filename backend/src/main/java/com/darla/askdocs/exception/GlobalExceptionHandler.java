package com.darla.askdocs.exception;

import com.darla.askdocs.dto.common.ApiError;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.enums.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static com.darla.askdocs.enums.ErrorCode.INTERNAL_SERVER_ERROR;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        log.warn("Unauthorized access attempt at {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), ex.getErrorCode());
    }

    @ExceptionHandler(AskDocksException.class)
    public ResponseEntity<ApiResponse<Void>> handleAskDocksException(AskDocksException ex) {
        return buildResponse(ex.getHttpStatus(), ex.getMessage(), ex.getErrorCode());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequestBody(MethodArgumentNotValidException ex) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                ErrorCode.INVALID_REQUEST_BODY
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequestParameter(MethodArgumentTypeMismatchException ex) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request parameter: " + ex.getName(),
                ErrorCode.INVALID_PARAMETER
        );
    }

    private ResponseEntity<ApiResponse<Void>> buildResponse(
            HttpStatus status,
            String message,
            ErrorCode errorCode
    ) {
        ApiError apiError = ApiError.of(errorCode, message);
        ApiResponse<Void> response = ApiResponse.error(apiError, message);
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(
                        ApiError.of(INTERNAL_SERVER_ERROR, ex.getMessage()),
                        "An unexpected error occurred. Please try again or contact support.")
                );
    }

}
