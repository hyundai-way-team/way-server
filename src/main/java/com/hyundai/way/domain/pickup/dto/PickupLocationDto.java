package com.hyundai.way.domain.pickup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PickupLocationDto(
        @Schema(description = "확정한 픽업 지점의 화면 표시용 도로명 주소입니다.", example = "서울특별시 서대문구 예시로 12")
        @NotBlank @Size(max = 255) String address,
        @Schema(description = "확정한 핀의 위도입니다. 단위는 도(°)입니다.", example = "37.55624")
        @NotNull
        @DecimalMin(value = "-90", message = "위도는 -90에서 90 사이여야 합니다.")
        @DecimalMax(value = "90", message = "위도는 -90에서 90 사이여야 합니다.")
        Double latitude,
        @Schema(description = "확정한 핀의 경도입니다. 단위는 도(°)입니다.", example = "126.93683")
        @NotNull
        @DecimalMin(value = "-180", message = "경도는 -180에서 180 사이여야 합니다.")
        @DecimalMax(value = "180", message = "경도는 -180에서 180 사이여야 합니다.")
        Double longitude
) {
}
