package com.hyundai.way.domain.pickup.exception;

import com.hyundai.way.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum PickupErrorCode implements ErrorCode {

    PICKUP_NOT_FOUND(HttpStatus.NOT_FOUND, "PICKUP_NOT_FOUND", "존재하지 않는 픽업입니다."),

    INVALID_PICKUP_CREDENTIALS(HttpStatus.BAD_REQUEST, "INVALID_PICKUP_CREDENTIALS", "access_token 쿠키를 보내 주세요."),

    PASSENGER_PICKUP_ACCESS_ENDED(HttpStatus.FORBIDDEN, "PASSENGER_PICKUP_ACCESS_ENDED", "완료된 픽업은 동승자가 조회할 수 없습니다."),

    INVITATION_UNAVAILABLE(HttpStatus.FORBIDDEN, "INVITATION_UNAVAILABLE", "사용할 수 없는 초대입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
