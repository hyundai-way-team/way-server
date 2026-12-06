package com.hyundai.way.domain.pickup.service;

import com.hyundai.way.domain.driver.domain.DriverAccount;
import com.hyundai.way.domain.driver.repository.DriverAccountRepository;
import com.hyundai.way.domain.invitation.exception.InviationErrorCode;
import com.hyundai.way.domain.invitation.exception.InviationException;
import com.hyundai.way.domain.pickup.domain.Location;
import com.hyundai.way.domain.pickup.domain.Pickup;
import com.hyundai.way.domain.pickup.dto.request.GetPickupCommand;
import com.hyundai.way.domain.pickup.repository.PickupRepository;
import com.hyundai.way.global.security.PassengerAccessTokenProvider;
import com.nimbusds.jose.JOSEException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ActiveProfiles("test")
@ExtendWith(MockitoExtension.class)
class PickupServiceTest {

    public static final long PICKUP_ID = 10L;

    @Mock
    private PickupRepository pickupRepository;

    @Mock
    private DriverAccountRepository driverAccountRepository;

    @Test
    @DisplayName("다른 픽업 조회 거부")
    void rejectsTokenIssueForAnotherPickup() throws JOSEException {
        //given
        String testSecret = Base64.getEncoder().encodeToString(new byte[32]);
        String ttl = "PT30M";
        var tokenProvider = new PassengerAccessTokenProvider(testSecret, ttl);

        PickupService pickupService = new PickupService(
                pickupRepository,
                driverAccountRepository,
                "https://passenger.example.test",
                ttl,
                tokenProvider
        );

        DriverAccount driverAccount = DriverAccount.create("token-hash", ttl);

        Pickup pickup = Pickup.create(
                "request-1", "12가 3456", "테스트 동승자",
                Location.create("테스트 장소", 37.5, 127.0),
                null, driverAccount);
        ReflectionTestUtils.setField(pickup, "id", PICKUP_ID);

        //when & then
        when(pickupRepository.findById(PICKUP_ID)).thenReturn(Optional.of(pickup));

        Long anotherPickupId = 101L;
        String tokenForAnotherPickup = tokenProvider.issue(anotherPickupId);

        assertThatThrownBy(() -> pickupService.getPickupForPassenger(
                new GetPickupCommand(PICKUP_ID), tokenForAnotherPickup))
                .isInstanceOfSatisfying(InviationException.class, exception -> assertThat(exception.getErrorCode())
                                .isEqualTo(InviationErrorCode.INVALID_ACCESS_TOKEN));

    }
}
