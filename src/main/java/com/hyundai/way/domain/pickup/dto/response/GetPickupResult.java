package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.Locaion;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import jakarta.annotation.Nullable;

public record GetPickupResult(
        PickupStatus status,
        @Nullable Long remainingWaitMs,
        @Nullable String vehicleNumber,
        Locaion location,
        String passengerName,
        @Nullable String passengerPhoneNumber,
        String destination
) {
}
