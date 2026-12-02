package com.darla.askdocs.exception;

import com.darla.askdocs.dto.common.ErrorCode;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AskDocksException extends RuntimeException{

    private final HttpStatus httpStatus;
    private final ErrorCode errorCode;

    public AskDocksException(HttpStatus httpStatus, ErrorCode errorCode, String message) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public AskDocksException(HttpStatus httpStatus, ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

    public AskDocksException(HttpStatus httpStatus, ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }
}
