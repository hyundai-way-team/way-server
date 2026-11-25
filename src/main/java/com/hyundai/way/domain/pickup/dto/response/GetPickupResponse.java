package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.Locaion;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import com.hyundai.way.domain.pickup.dto.PickupLocationDto;
import jakarta.annotation.Nullable;

public record GetPickupResponse(
        PickupDetails result
) {
    public static GetPickupResponse from(GetPickupResult result) {
        Locaion location = result.location();
        return new GetPickupResponse(new PickupDetails(
                result.status(),
                result.remainingWaitMs(),
                result.vehicleNumber(),
                new PickupLocationDto(location.getAddress(), location.getLatitude(), location.getLongitude()),
                new Passenger(result.passengerName(), result.passengerPhoneNumber()),
                result.destination()
        ));
    }

    public record PickupDetails(
            PickupStatus status,
            @Nullable Long remainingWaitMs,
            @Nullable String vehicleNumber,
            PickupLocationDto location,
            Passenger passenger,
            String destination
    ) {
    }

    public record Passenger(
            String name,
            @Nullable String phoneNumber
    ) {
    }
}
