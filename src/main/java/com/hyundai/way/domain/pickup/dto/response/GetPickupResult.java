package com.hyundai.way.domain.pickup.dto.response;

import com.hyundai.way.domain.pickup.domain.Locaion;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import jakarta.annotation.Nullable;

import static com.hyundai.way.domain.pickup.dto.response.GetPickupResponse.*;

public record GetPickupResult(
        PickupStatus status,
        @Nullable Long remainingWaitMs,
        @Nullable String vehicleNumber,
        PickupLocation location,
        Passenger passenger,
        String destination
) {
    public static GetPickupResult ofMoving(
            PickupStatus status, String vehicleNumber, Locaion location, Passenger passenger, String destination) {
        PickupLocation pickupLocation = new PickupLocation(location.getAddress(), location.getLatitude(), location.getLongitude());
        return new GetPickupResult(status, null, vehicleNumber, pickupLocation, passenger, destination);
    }

    public static GetPickupResult ofWaiting(
            PickupStatus status, Long remainingWaitMs, String vehicleNumber,
            Locaion location, Passenger passenger, String destination) {
        PickupLocation pickupLocation = new PickupLocation(location.getAddress(), location.getLatitude(), location.getLongitude());
        return new GetPickupResult(status, remainingWaitMs, vehicleNumber, pickupLocation, passenger, destination);
    }
}
