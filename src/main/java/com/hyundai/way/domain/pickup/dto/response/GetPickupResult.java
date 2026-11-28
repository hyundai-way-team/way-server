package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.Location;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import jakarta.annotation.Nullable;

public record GetPickupResult(
        PickupStatus status,
        @Nullable Long remainingWaitMs,
        @Nullable String vehicleNumber,
        Location pickupLocation,
        String passengerName,
        @Nullable String passengerPhoneNumber,
        @Nullable String destination
) {
}
