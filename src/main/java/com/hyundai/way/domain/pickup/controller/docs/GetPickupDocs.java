package com.hyundai.way.domain.pickup.controller.docs;

import com.hyundai.way.domain.pickup.dto.response.GetPickupResponse;
import com.hyundai.way.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "픽업 조회",
        description = """
                동승자 웹이 최초 진입, 새로고침 또는 재접속 시 현재 픽업 상태와 확정 위치를 조회합니다.
                참여 코드 교환에서 받은 `access_token` 쿠키가 필요합니다.
                """,
        parameters = {
                @Parameter(name = "pickupId", in = ParameterIn.PATH, required = true,
                        description = "동승자 참여 코드 교환 응답에서 받은 픽업 식별자입니다.",
                        example = "123"),
                @Parameter(name = ACCESS_TOKEN_COOKIE, in = ParameterIn.COOKIE, required = true,
                        description = "동승자 웹에서 참여 코드 교환으로 발급받아 브라우저가 전송하는 세션 쿠키입니다.")
        },
        responses = {
                @ApiResponse(responseCode = "200", description = "현재 픽업 상태와 정보를 반환합니다.",
                        content = @Content(mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = GetPickupResponse.class),
                                examples = @ExampleObject(name = "이동 중 (MOVING)", value = """
                                        {
                                          "status": "MOVING",
                                          "remainingWaitMs": null,
                                          "vehicleNumber": "12가 3456",
                                          "pickupLocation": {
                                            "address": "서울특별시 서대문구 예시로 12",
                                            "latitude": 37.55624,
                                            "longitude": 126.93683
                                          },
                                          "passenger": {
                                            "name": "김동승",
                                            "phoneNumber": null
                                          },
                                          "destination": null
                                        }
                                        """))),
                @ApiResponse(responseCode = "400", description = """
                        - `INVALID_REQUEST` — `pickupId`를 64비트 정수로 읽을 수 없습니다.
                        - `INVALID_PICKUP_CREDENTIALS` — `access_token` 쿠키가 없거나 공백입니다.
                        """,
                        content = @Content(mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = ErrorResponse.class),
                                examples = {
                                        @ExampleObject(name = "잘못된 픽업 ID", value = """
                                                {"code": "INVALID_REQUEST", "message": "입력값을 확인해 주세요."}
                                                """),
                                        @ExampleObject(name = "동승자 쿠키 누락", value = """
                                                {"code": "INVALID_PICKUP_CREDENTIALS", "message": "access_token 쿠키를 보내 주세요."}
                                                """)
                                })),
                @ApiResponse(responseCode = "401", description = """
                        `INVALID_ACCESS_TOKEN` — 동승자 토큰이 만료되었거나 유효하지 않거나 다른 픽업에 발급된 토큰입니다.
                        """,
                        content = @Content(mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = ErrorResponse.class),
                                examples = @ExampleObject(value = """
                                        {"code": "INVALID_ACCESS_TOKEN", "message": "유효하지 않은 동승자 인증 토큰입니다."}
                                        """))),
                @ApiResponse(responseCode = "403", description = """
                        `PASSENGER_PICKUP_ACCESS_ENDED` — 유효한 동승자 토큰으로 완료된 픽업의 조회를 요청했습니다.
                        """,
                        content = @Content(mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = ErrorResponse.class),
                                examples = @ExampleObject(value = """
                                        {"code": "PASSENGER_PICKUP_ACCESS_ENDED", "message": "완료된 픽업은 동승자가 조회할 수 없습니다."}
                                        """))),
                @ApiResponse(responseCode = "404", description = "`PICKUP_NOT_FOUND` — 요청한 ID의 픽업이 존재하지 않습니다.",
                        content = @Content(mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = ErrorResponse.class),
                                examples = @ExampleObject(value = """
                                        {"code": "PICKUP_NOT_FOUND", "message": "존재하지 않는 픽업입니다."}
                                        """)))
        }
)
public @interface GetPickupDocs {
}
