package com.darla.askdocs.dto.common;

public enum ErrorCode {

    // 100 - Informational (rarely used in APIs)


    // 200 - Success (normally not used for errors)


    // 400 - Client Errors
    BAD_REQUEST("Bad request"),
    VALIDATION_FAILED("Validation failed"),
    INVALID_REQUEST_BODY("Invalid request body"),
    INVALID_PARAMETER("Invalid request parameter"),
    DUPLICATE_ENTRY("Duplicate entry found"),
    DATA_INTEGRITY_VIOLATION("Database integrity violation"),


    // 401 - Authentication Errors
    AUTHENTICATION_REQUIRED("Authentication required"),
    INVALID_CREDENTIALS("Invalid username or password"),
    SESSION_EXPIRED("Your session has expired. Please log in again"),
    INVALID_TOKEN("Invalid token provided"),


    // 403 - Authorization Errors
    FORBIDDEN("Access forbidden"),


    // 404 - Resource Errors
    RESOURCE_NOT_FOUND("Requested resource not found"),


    // 405 - Method Errors
    METHOD_NOT_ALLOWED("HTTP method not allowed"),


    // 500 - Server Errors
    INTERNAL_SERVER_ERROR("Something went wrong. Please try again later."),
    SERVICE_UNAVAILABLE("Service unavailable. Please try again later.");


    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getMessage() {
        return defaultMessage;
    }
}