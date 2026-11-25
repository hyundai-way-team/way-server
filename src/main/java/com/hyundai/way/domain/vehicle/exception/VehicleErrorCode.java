package com.hyundai.way.domain.vehicle.exception;

import com.hyundai.way.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum VehicleErrorCode implements ErrorCode {
    VEHICLE_NOT_REGISTERED(HttpStatus.FORBIDDEN, "VEHICLE_NOT_REGISTERED", "등록되지 않은 차량입니다."),
    VEHICLE_NOT_PICKUP_OWNER(HttpStatus.FORBIDDEN, "VEHICLE_NOT_PICKUP_OWNER", "해당 픽업에 접근할 권한이 없는 차량입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
