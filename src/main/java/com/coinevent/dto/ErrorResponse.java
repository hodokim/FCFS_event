package com.coinevent.dto;

import com.coinevent.exception.ErrorCode;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
public class ErrorResponse {

    private final LocalDateTime timestamp = LocalDateTime.now();
    private final int status;
    private final String error;
    private final String code;
    private final String message;
    private final String traceId;

    public ErrorResponse(ErrorCode errorCode) {
        this.status = errorCode.getStatus().value();
        this.error = errorCode.getStatus().getReasonPhrase();
        this.code = errorCode.getCode();
        this.message = errorCode.getMessage();
        this.traceId = UUID.randomUUID().toString();
    }
}