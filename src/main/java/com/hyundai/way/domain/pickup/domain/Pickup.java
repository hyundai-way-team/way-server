package com.hyundai.way.domain.pickup.domain;

import com.hyundai.way.domain.invitation.domain.Invitation;
import com.hyundai.way.domain.pickup.exception.PickupErrorCode;
import com.hyundai.way.domain.pickup.exception.PickupException;
import com.hyundai.way.domain.vehicle.domain.Vehicle;
import com.hyundai.way.global.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Table(
        name = "pickup",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_pickup_vehicle_key_request_id",
                        columnNames = {"vehicle_key", "request_id"}
                )
        }
)
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pickup extends BaseEntity {

    @Id @GeneratedValue
    @Column(name = "pickup_id")
    private Long id;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "pickup_status", nullable = false)
    private PickupStatus status;

    @Column(name = "vehicle_number")
    private String vehicleNumber;

    @Column(name = "passenger_name", nullable = false)
    private String passengerName;

    @Embedded
    private Location pickupLocation;

    @Column(name = "destination_address")
    private String destination;

    @Column(name = "waiting_ends_at")
    private Instant waitingEndsAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_key", nullable = false)
    private Vehicle vehicle;

    @OneToOne(mappedBy = "pickup", cascade = CascadeType.PERSIST)
    private Invitation invitation;

    @OneToOne(mappedBy = "pickup", cascade = CascadeType.PERSIST)
    private Completion completion;

    //=== Constructor ===
    @Builder(access = AccessLevel.PRIVATE)
    private Pickup(String requestId, PickupStatus status, String vehicleNumber, String passengerName,
                   Location pickupLocation, String destination, Instant waitingEndsAt) {
        this.requestId = requestId;
        this.status = status;
        this.vehicleNumber = vehicleNumber;
        this.passengerName = passengerName;
        this.pickupLocation = pickupLocation;
        this.destination = destination;
        this.waitingEndsAt = waitingEndsAt;
    }

    public static Pickup create(
            String requestId, String vehicleNumber, String passengerName, Location pickupLocation,
            String destination, Vehicle vehicle) {
        Pickup build = Pickup.builder()
                .requestId(requestId)
                .status(PickupStatus.MOVING)
                .vehicleNumber(normalizeBlankToNull(vehicleNumber))
                .passengerName(passengerName)
                .pickupLocation(pickupLocation)
                .destination(destination)
                .waitingEndsAt(null)
                .build();

        build.connectWithVehicle(vehicle);
        return build;
    }

    private static String normalizeBlankToNull(String vehicleNumber) {
        return vehicleNumber == null || vehicleNumber.isBlank() ? null : vehicleNumber;
    }

    //=== Util Method ==

    public void connectWithVehicle(Vehicle vehicle) {
        vehicle.getPickups().add(this);
        this.vehicle = vehicle;
    }

    public void connectWithInvitation(Invitation invitation) {
        Objects.requireNonNull(invitation, "invitation is not null");
        this.invitation = invitation;
    }

    public void connectWithCompletion(Completion completion) {
        Objects.requireNonNull(completion, "completion is not null");
        this.completion = completion;
    }

    //=== Domain Polish ===

    //TODO: waitingEndsAt 추가 메서드 제작

    public Long resolveRemainingWaitMs(Instant now) {
        return switch (this.status) {
            case WATING -> calculateWaitTimeLeft(now);
            case MOVING -> null;
        };
    }

    public boolean isCompleted() {
        return this.completion != null;
    }

    private Long calculateWaitTimeLeft(Instant now) {
        //TODO: 남은 시간 계산하는 도메인 로직 작성
        return null;
    }
}
