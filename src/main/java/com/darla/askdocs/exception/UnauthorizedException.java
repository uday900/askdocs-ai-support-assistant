package com.darla.askdocs.exception;

import com.darla.askdocs.dto.common.ErrorCode;
import org.springframework.http.HttpStatus;

public class UnauthorizedException extends AskDocksException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, ErrorCode.AUTHENTICATION_REQUIRED, message);
    }

    public UnauthorizedException(String message, ErrorCode errorCode) {
        super(HttpStatus.UNAUTHORIZED, errorCode, message);
    }

}