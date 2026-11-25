package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.PickupStatus;
import jakarta.annotation.Nullable;

public record GetPickupResponse(
        GetPickupResult result
) {
    public record Passenger(
            String name,
            @Nullable String phoneNumber
    ) {
    }

    public record PickupLocation(
            String address,
            Double latitude,
            Double longitude
    ) {}

    public static GetPickupResponse create(GetPickupResult result) {
        return new GetPickupResponse(result);
    }
}
