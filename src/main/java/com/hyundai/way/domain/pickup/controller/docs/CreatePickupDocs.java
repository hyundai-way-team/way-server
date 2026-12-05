package com.hyundai.way.domain.pickup.controller.docs;

import com.hyundai.way.domain.pickup.dto.response.PickupCreateResponse;
import com.hyundai.way.global.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "픽업 생성 및 초대 링크 발급",
        description = """
                운전자 앱이 동승자 정보와 운전자가 확정한 픽업 지점을 보내 픽업 한 건과 초대 링크를 생성합니다.

                - 익명 운전자 계정 연동 전에는 같은 `requestId`를 다시 보내도 새 픽업을 생성합니다.
                - 초대 링크는 최초 발급 후 30분간 유효합니다.
                - 운전자 앱은 응답받은 `invitationWebURL`을 `#code`까지 포함해 그대로 문자로 보냅니다.
                  문자 발송에 실패하면 같은 링크로 발송을 다시 시도합니다.
                """,
        responses = {
                @ApiResponse(responseCode = "201", description = "픽업과 초대 링크를 생성했습니다.",
                        headers = @Header(
                                name = "Location", description = "생성된 픽업 리소스의 경로",
                                schema = @Schema(type = "string", example = "/api/v1/pickups/123")),
                        content = @Content(
                                mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = PickupCreateResponse.class))),
                @ApiResponse(
                        responseCode = "400",
                        description = """
                        `INVALID_REQUEST` — 읽을 수 없는 JSON, 필수값 누락 또는 입력값 검증 실패입니다.
                        필드 검증에 실패하면 `errors`에 필드 경로와 메시지를 반환합니다.
                        """,
                        content = @Content(
                                mediaType = APPLICATION_JSON_VALUE,
                                schema = @Schema(implementation = ErrorResponse.class),
                                examples = @ExampleObject(name = "좌표 범위 초과", value = """
                                        {
                                          "code": "INVALID_REQUEST",
                                          "message": "입력값을 확인해 주세요.",
                                          "errors": [{"field": "pickupLocation.latitude", "message": "위도는 -90에서 90 사이여야 합니다."}]
                                        }
                                        """)))
        }
)
public @interface CreatePickupDocs {
}
