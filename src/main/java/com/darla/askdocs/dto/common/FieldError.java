package com.darla.askdocs.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

/**
 * Represents a single field-level validation failure.
 */
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FieldError {

    /** The request field path that failed validation (e.g., "user.email"). */
    private final String field;

    /** Description of why the field failed validation. */
    private final String message;

    /** The value that was rejected. May be null for missing required fields. */
    private final Object rejectedValue;

    public static FieldError of(String field, String message) {
        return FieldError.builder().field(field).message(message).build();
    }

    public static FieldError of(String field, String message, Object rejectedValue) {
        return FieldError.builder().field(field).message(message).rejectedValue(rejectedValue).build();
    }
}
