package com.hyundai.way.domain.pickup.dto.request;

import com.hyundai.way.domain.pickup.domain.Location;
import com.hyundai.way.domain.pickup.dto.PickupLocationDto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PickupCreateRequest(
        // TODO: 익명 운전자 계정 연동 후, 같은 출발 시도를 재요청할 때는 최초 요청의 requestId를 다시 보내도록 API 명세에 명시한다.
        @Schema(description = "운전자 앱이 출발 시도마다 생성하는 식별자입니다.",
                example = "pickup-request-example-1")
        @NotBlank @Size(max = 255) String requestId,

        @Schema(description = "동승자 웹 표시용 차량 번호입니다. 입력하면 픽업 조회 응답에 포함합니다.",
                types = {"string", "null"}, example = "12가 3456")
        @Size(max = 255) String vehicleNumber,

        @Schema(description = "초대할 동승자 한 명의 정보입니다.")
        @NotNull @Valid Passenger passenger,

        @Schema(description = "운전자가 마지막으로 확정한 픽업 지점입니다.")
        @NotNull @Valid PickupLocationDto pickupLocation,

        @Schema(description = "동승자가 탑승한 뒤의 최종 목적지 주소입니다. 입력하지 않으면 필드를 생략하거나 null을 보냅니다.",
                types = {"string", "null"}, example = "서울특별시 마포구 예시로 24")
        @Size(max = 255) String destination
) {

    public PickupCreateCommand toCommand() {
        return new PickupCreateCommand(
                requestId,
                vehicleNumber,
                passenger.name(),
                passenger.phoneNumber(),
                Location.create(pickupLocation.address(), pickupLocation.latitude(), pickupLocation.longitude()),
                destination
        );
    }

    public record Passenger(
            @Schema(description = "동승자 이름입니다.", example = "김서연")
            @NotBlank @Size(max = 255) String name,
            @Schema(description = "차량 앱의 문자 발송에 사용할 동승자 전화번호입니다. 생성 요청에서는 생략하거나 null을 보낼 수 있습니다.",
                    types = {"string", "null"})
            String phoneNumber
    ) {
    }
}
