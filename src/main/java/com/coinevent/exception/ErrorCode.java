package com.coinevent.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C001", "서버 내부 오류가 발생했습니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "C002", "유효하지 않은 입력 값입니다."),


    COIN_NOT_ENOUGH(HttpStatus.BAD_REQUEST, "B001", "보유한 코인이 부족합니다."),
    COIN_ACQUISITION_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "B002", "사용자 당 최대 3개의 코인만 가질 수 있습니다."),
    COIN_OUT_OF_STOCK(HttpStatus.BAD_REQUEST, "B003", "남아있는 응모 코인이 없습니다."),
    ENTRY_NOT_FOUND(HttpStatus.NOT_FOUND, "B004", "해당 쿠폰에 대한 응모 내역이 없습니다.");


    private final HttpStatus status;
    private final String code;
    private final String message;
}