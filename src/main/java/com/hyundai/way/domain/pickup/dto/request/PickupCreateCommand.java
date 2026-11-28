package com.hyundai.way.domain.pickup.dto.request;

import com.hyundai.way.domain.pickup.domain.Location;

public record PickupCreateCommand(
        String requestId,
        String vehicleNumber,
        String passengerName,
        String passengerPhoneNumber,
        Location pickupLocation,
        String destination
) {
}
