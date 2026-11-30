package com.hyundai.way.domain.invitation.dto.response;

import org.jspecify.annotations.Nullable;

public record ExchangeInvitationResult(
        Long pickupId,
        @Nullable String newAccessToken
) {
    public static ExchangeInvitationResult firstExchange(Long pickupId, String newAccessToken) {
        return new ExchangeInvitationResult(pickupId, newAccessToken);
    }

    public static ExchangeInvitationResult reentry(Long pickupId) {
        return new ExchangeInvitationResult(pickupId, null);
    }
}
