package com.hyundai.way.domain.pickup.dto.request;

import com.hyundai.way.domain.pickup.domain.Locaion;

public record PickupCreateCommand(
        String requestId,
        String vehicleNumber,
        String passengerName,
        String passengerPhoneNumber,
        Locaion pickupLocation,
        String destination
) {
}
