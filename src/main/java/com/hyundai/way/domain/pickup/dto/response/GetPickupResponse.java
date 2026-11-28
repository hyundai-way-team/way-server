package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.Location;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import com.hyundai.way.domain.pickup.dto.PickupLocationDto;
import jakarta.annotation.Nullable;

public record GetPickupResponse(
        PickupStatus status,
        @Nullable Long remainingWaitMs,
        @Nullable String vehicleNumber,
        PickupLocationDto pickupLocation,
        Passenger passenger,
        @Nullable String destination
) {
    public static GetPickupResponse from(GetPickupResult result) {
        Location pickupLocation = result.pickupLocation();
        return new GetPickupResponse(
                result.status(),
                result.remainingWaitMs(),
                result.vehicleNumber(),
                new PickupLocationDto(pickupLocation.getAddress(), pickupLocation.getLatitude(), pickupLocation.getLongitude()),
                new Passenger(result.passengerName(), result.passengerPhoneNumber()),
                result.destination());
    }

    public record Passenger(
            String name,
            @Nullable String phoneNumber
    ) {
    }
}
