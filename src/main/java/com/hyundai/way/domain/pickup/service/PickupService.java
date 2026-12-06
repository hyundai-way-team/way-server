package com.hyundai.way.domain.pickup.service;

import com.hyundai.way.domain.driver.domain.DriverAccount;
import com.hyundai.way.domain.driver.repository.DriverAccountRepository;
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
import com.hyundai.way.global.security.PassengerAccessTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@Transactional(readOnly = true)
public class PickupService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration INVITATION_VALIDITY = Duration.ofMinutes(30);

    private final PickupRepository pickupRepository;
    private final DriverAccountRepository driverAccountRepository;

    private final String invitationWebBaseUrl;
    private final String credentialTtl;
    private final PassengerAccessTokenProvider passengerAccessTokenProvider;

    private final ConcurrentMap<Long, InvitationLink> invitationLinks = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, String> passengerPhoneNumbersByPickupId = new ConcurrentHashMap<>();

    //=== Constructor ===

    public PickupService(PickupRepository pickupRepository,
                         DriverAccountRepository driverAccountRepository,
                         @Value("${way.pickup.invitation-web-base-url}") String invitationWebBaseUrl,
                         @Value("${way.driver.auth.credential-ttl}") String credentialTtl,
                         PassengerAccessTokenProvider passengerAccessTokenProvider) {
        this.pickupRepository = pickupRepository;
        this.driverAccountRepository = driverAccountRepository;
        this.invitationWebBaseUrl = invitationWebBaseUrl;
        this.credentialTtl = credentialTtl;
        this.passengerAccessTokenProvider = passengerAccessTokenProvider;
    }

    //== Service Transactional ===

    //TODO: 픽업 생성 중복 요청 여부에 따라 기존 초대링크 반환할지 픽업 새로 생성할지 로직 필요.
    // 운전자 계정 인증 기능 이후에 진행하면 됨.
    @Transactional
    public PickupCreateResult createPickupWithInvitation(PickupCreateCommand command) {
        Instant now = Instant.now();
        String participationCode = ParticipationCode.generate(SECURE_RANDOM);

        DriverAccount driverAccount = issueDriverAccount(now);
        Pickup pickup = registerPickupWithInvitation(command, driverAccount, participationCode, now);

        String invitationUrl = createInvitationUrl(participationCode);
        cacheInviationDetails(pickup.getId(), invitationUrl, command.passengerPhoneNumber(), now);

        return PickupCreateResult.from(pickup.getId(), invitationUrl);
    }

    public GetPickupResult getPickupForPassenger(GetPickupCommand command, String accessToken) {
        Pickup pickup = findPickup(command.pickupId());
        validatePassengerAccessToken(pickup.getId(), accessToken);
        validatePickupNotCompleted(pickup);

        return toGetPickupResult(pickup);
    }

    //=== Private Method ===

    private DriverAccount issueDriverAccount(Instant now) {
        String credentialExpiresAt = now.plus(Duration.parse(credentialTtl)).toString();

        // TODO: 해시된 토큰 발급하여 주입 필요
        return createDriverAccount(credentialExpiresAt);
    }

    private DriverAccount createDriverAccount(String credentialExpiresAt) {
        DriverAccount driverAccount = DriverAccount.create("token-hash", credentialExpiresAt);
        driverAccountRepository.save(driverAccount);
        return driverAccount;
    }

    private Pickup registerPickupWithInvitation(
            PickupCreateCommand command,
            DriverAccount driverAccount,
            String participationCode,
            Instant now) {
        Instant expiresAt = now.plus(INVITATION_VALIDITY);
        Pickup pickup = Pickup.create(
                command.requestId(), command.vehicleNumber(), command.passengerName(),
                command.pickupLocation(), command.destination(), driverAccount);
        Invitation.create(pickup, ParticipationCode.lookupKey(participationCode), expiresAt);

        // TODO: 익명 운전자 계정 인증 연동 후 계정 ID와 requestId로 픽업 생성 재시도를 처리한다.
        //  같은 계정의 같은 요청이면 기존 pickupId와 유효한 초대 링크를 반환한다.
        return pickupRepository.save(pickup);
    }

    private void cacheInviationDetails(Long pickupId, String invitationUrl, String passenngerPhoneNumber, Instant now) {
        Instant expiresAt = now.plus(INVITATION_VALIDITY);
        invitationLinks.values().removeIf(link -> isExpired(link, now));
        rememberPickupDetails(pickupId, new InvitationLink(invitationUrl, expiresAt), passenngerPhoneNumber);
    }

    private GetPickupResult toGetPickupResult(Pickup pickup) {
        Long remainingWaitMs = pickup.resolveRemainingWaitMs(Instant.now());
        return new GetPickupResult(
                pickup.getStatus(),
                remainingWaitMs,
                pickup.getVehicleNumber(),
                pickup.getPickupLocation(),
                pickup.getPassengerName(),
                passengerPhoneNumbersByPickupId.get(pickup.getId()),
                pickup.getDestination());
    }

    private String createInvitationUrl(String participationCode) {
        URI baseUrl = URI.create(invitationWebBaseUrl);
        if (baseUrl.getHost() == null || baseUrl.getUserInfo() != null
                || !("https".equalsIgnoreCase(baseUrl.getScheme()) || "http".equalsIgnoreCase(baseUrl.getScheme()))) {
            throw new IllegalStateException("way.pickup.invitation-web-base-url에 동승자 웹 주소를 설정해야 합니다.");
        }
        return baseUrl.resolve("/p/join#code=" + participationCode).toString();
    }

    private void rememberPassengerPhoneNumber(Long pickupId, String passengerPhoneNumber) {
        if (!StringUtils.hasText(passengerPhoneNumber)) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean readOnly) {
                passengerPhoneNumbersByPickupId.put(pickupId, passengerPhoneNumber);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    passengerPhoneNumbersByPickupId.remove(pickupId);
                }
            }
        });
    }

    private Pickup findPickup(Long pickupId) {
        return pickupRepository.findById(pickupId)
                .orElseThrow(() -> new PickupException(PickupErrorCode.PICKUP_NOT_FOUND));
    }

    private void validatePassengerAccessToken(Long pickupId, String accessToken) {
        if (!passengerAccessTokenProvider.isValidFor(pickupId, accessToken)) {
            throw new InviationException(InviationErrorCode.INVALID_ACCESS_TOKEN);
        }
    }

    private void validatePickupNotCompleted(Pickup pickup) {
        if (pickup.isCompleted()) {
            throw new PickupException(PickupErrorCode.PASSENGER_PICKUP_ACCESS_ENDED);
        }
    }

    private boolean isExpired(InvitationLink link, Instant now) {
        return !link.expiresAt().isAfter(now);
    }

    private void rememberPickupDetails(Long pickupId, InvitationLink link, String passengerPhoneNumber) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean readOnly) {
                invitationLinks.put(pickupId, link);
                if (StringUtils.hasText(passengerPhoneNumber)) {
                    passengerPhoneNumbersByPickupId.put(pickupId, passengerPhoneNumber);
                }
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    invitationLinks.remove(pickupId, link);
                    passengerPhoneNumbersByPickupId.remove(pickupId);
                }
            }
        });
    }

    private record InvitationLink(String url, Instant expiresAt) {}
}
