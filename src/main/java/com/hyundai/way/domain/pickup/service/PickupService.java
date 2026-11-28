package com.hyundai.way.domain.pickup.service;

import com.hyundai.way.domain.invitation.domain.Invitation;
import com.hyundai.way.domain.invitation.exception.InviationErrorCode;
import com.hyundai.way.domain.invitation.exception.InviationException;
import com.hyundai.way.domain.pickup.domain.Pickup;
import com.hyundai.way.domain.pickup.dto.request.GetPickupCommand;
import com.hyundai.way.domain.pickup.dto.request.PickupCreateCommand;
import com.hyundai.way.domain.pickup.dto.response.GetPickupResult;
import com.hyundai.way.domain.pickup.dto.response.PickupCreateResult;
import com.hyundai.way.domain.pickup.exception.PickupErrorCode;
import com.hyundai.way.domain.pickup.exception.PickupException;
import com.hyundai.way.domain.pickup.repository.PickupRepository;
import com.hyundai.way.global.security.ParticipationCode;
import com.hyundai.way.domain.vehicle.domain.Vehicle;
import com.hyundai.way.domain.vehicle.exception.VehicleErrorCode;
import com.hyundai.way.domain.vehicle.exception.VehicleException;
import com.hyundai.way.domain.vehicle.repository.VehicleRepository;
import com.hyundai.way.global.security.PassengerAccessTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Transactional(readOnly = true)
@Service
public class PickupService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration INVITATION_VALIDITY = Duration.ofMinutes(30);

    private final PickupRepository pickupRepository;
    private final VehicleRepository vehicleRepository;
    private final String invitationWebBaseUrl;
    private final PassengerAccessTokenProvider passengerAccessTokenProvider;

    private final ConcurrentMap<Long, InvitationLink> invitationLinks = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, VehicleAndPassengerDetail> vehicleAndPassengerDetailsByPickupId = new ConcurrentHashMap<>();

    public PickupService(PickupRepository pickupRepository, VehicleRepository vehicleRepository,
                         @Value("${way.pickup.invitation-web-base-url}") String invitationWebBaseUrl,
                         PassengerAccessTokenProvider passengerAccessTokenProvider) {
        this.pickupRepository = pickupRepository;
        this.vehicleRepository = vehicleRepository;
        this.invitationWebBaseUrl = invitationWebBaseUrl;
        this.passengerAccessTokenProvider = passengerAccessTokenProvider;
    }

    @Transactional
    public PickupCreateResult createPickup(PickupCreateCommand command, String vin) {
        Vehicle vehicle = findRegisteredVehicleForUpdate(vin);
        return pickupRepository.findByVehicleAndRequestId(vehicle, command.requestId())
                .map(pickup -> reuseInvitationLink(pickup.getId()))
                .orElseGet(() -> createPickupWithInvitation(command, vehicle));
    }

    
    public GetPickupResult getPickupForVehicle(GetPickupCommand command, String vin) {
        Pickup pickup = findPickup(command.pickupId());
        validateVehicleOwnership(vin, pickup);

        return toGetPickupResult(pickup);
    }

    public GetPickupResult getPickupForPassenger(GetPickupCommand command, String accessToken) {
        Pickup pickup = findPickup(command.pickupId());
        validatePassengerAccessToken(accessToken, pickup.getId());

        if (pickup.getCompletion() != null) {
            throw new PickupException(PickupErrorCode.PASSENGER_PICKUP_ACCESS_ENDED);
        }

        return toGetPickupResult(pickup);
    }

    private GetPickupResult toGetPickupResult(Pickup pickup) {
        Long remainingWaitMs = pickup.resolveRemainingWaitMs(Instant.now());
        VehicleAndPassengerDetail detail = vehicleAndPassengerDetailsByPickupId.get(pickup.getId());
        String phoneNumber = detail == null ? null : detail.passengerPhoneNumber();
        String vehicleNumber = detail == null ? null : detail.vehicleNumber();

        return new GetPickupResult(
                pickup.getStatus(),
                remainingWaitMs,
                vehicleNumber,
                pickup.getPickupLocation(),
                pickup.getPassengerName(),
                phoneNumber,
                pickup.getDestination());
    }

    private Vehicle findRegisteredVehicleForUpdate(String vin) {
        return vehicleRepository.findByVehicleKeyForUpdate(vin)
                .filter(registeredVehicle -> vin.equals(registeredVehicle.getVehicleKey()))
                .orElseThrow(() -> new VehicleException(VehicleErrorCode.VEHICLE_NOT_REGISTERED));
    }

    private PickupCreateResult createPickupWithInvitation(PickupCreateCommand command, Vehicle vehicle) {
        String participationCode = ParticipationCode.generate(SECURE_RANDOM);
        String invitationUrl = createInvitationUrl(participationCode);
        Instant now = Instant.now();
        Instant expiresAt = now.plus(INVITATION_VALIDITY);

        Pickup pickup = Pickup.create(
                command.requestId(), command.passengerName(), command.pickupLocation(), command.destination(), vehicle);
        Invitation.create(pickup, ParticipationCode.lookupKey(participationCode), expiresAt);

        Long pickupId = pickupRepository.save(pickup).getId();
        invitationLinks.values().removeIf(link -> isExpired(link, now));
        rememberInvitationLink(pickupId, new InvitationLink(invitationUrl, expiresAt));
        return PickupCreateResult.from(pickupId, invitationUrl);
    }

    private PickupCreateResult reuseInvitationLink(Long pickupId) {
        InvitationLink link = invitationLinks.get(pickupId);
        if (link == null) {
            throw new PickupException(PickupErrorCode.INVITATION_LINK_UNAVAILABLE);
        }
        if (isExpired(link, Instant.now())) {
            invitationLinks.remove(pickupId, link);
            throw new PickupException(PickupErrorCode.INVITATION_LINK_UNAVAILABLE);
        }
        return PickupCreateResult.from(pickupId, link.url());
    }

    private boolean isExpired(InvitationLink link, Instant now) {
        return !link.expiresAt().isAfter(now);
    }

    private String createInvitationUrl(String participationCode) {
        URI baseUrl = URI.create(invitationWebBaseUrl);
        if (baseUrl.getHost() == null || baseUrl.getUserInfo() != null
                || !("https".equalsIgnoreCase(baseUrl.getScheme()) || "http".equalsIgnoreCase(baseUrl.getScheme()))) {
            throw new IllegalStateException("way.pickup.invitation-web-base-url에 동승자 웹 주소를 설정해야 합니다.");
        }
        return baseUrl.resolve("/p/join#code=" + participationCode).toString();
    }

    private void rememberInvitationLink(Long pickupId, InvitationLink link) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean readOnly) {
                invitationLinks.put(pickupId, link);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    invitationLinks.remove(pickupId, link);
                }
            }
        });
    }

    private Pickup findPickup(Long pickupId) {
        return pickupRepository.findById(pickupId)
                .orElseThrow(() -> new PickupException(PickupErrorCode.PICKUP_NOT_FOUND));
    }

    private void validatePassengerAccessToken(String accessToken, Long pickupId) {
        if (!passengerAccessTokenProvider.isValidFor(accessToken, pickupId)) {
            throw new InviationException(InviationErrorCode.INVALID_ACCESS_TOKEN);
        }
    }

    private void validateVehicleOwnership(String vin, Pickup pickup) {
        Vehicle vehicle = vehicleRepository.findById(vin)
                .orElseThrow(() -> new VehicleException(VehicleErrorCode.VEHICLE_NOT_REGISTERED));

        if (!vehicle.getVehicleKey().equals(pickup.getVehicle().getVehicleKey())) {
            throw new VehicleException(VehicleErrorCode.VEHICLE_NOT_PICKUP_OWNER);
        }
    }

    private record InvitationLink(String url, Instant expiresAt) {}
    private record VehicleAndPassengerDetail(String vehicleNumber, String passengerPhoneNumber) {}
}
