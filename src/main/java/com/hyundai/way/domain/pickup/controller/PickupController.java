package com.hyundai.way.domain.pickup.controller;

import com.hyundai.way.domain.pickup.controller.docs.CreatePickupDocs;
import com.hyundai.way.domain.pickup.controller.docs.GetPickupDocs;
import com.hyundai.way.domain.pickup.dto.request.GetPickupCommand;
import com.hyundai.way.domain.pickup.dto.request.PickupCreateCommand;
import com.hyundai.way.domain.pickup.dto.request.PickupCreateRequest;
import com.hyundai.way.domain.pickup.dto.response.GetPickupResponse;
import com.hyundai.way.domain.pickup.dto.response.GetPickupResult;
import com.hyundai.way.domain.pickup.dto.response.PickupCreateResponse;
import com.hyundai.way.domain.pickup.dto.response.PickupCreateResult;
import com.hyundai.way.domain.pickup.exception.PickupErrorCode;
import com.hyundai.way.domain.pickup.exception.PickupException;
import com.hyundai.way.domain.pickup.service.PickupService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static com.hyundai.way.global.security.AuthConstants.VIN;

@Tag(name = "픽업 API", description = "픽업 생성과 조회 등에 사용하는 API")
@RestController
@RequestMapping(PickupController.PICKUPS_PATH)
@RequiredArgsConstructor
public class PickupController {

    static final String PICKUPS_PATH = "/api/v1/pickups";

    private final PickupService pickupService;

    @CreatePickupDocs
    @PostMapping
    public ResponseEntity<PickupCreateResponse> create(
            @RequestHeader(VIN) @NotBlank String vin,
            @Valid @RequestBody PickupCreateRequest request) {
        PickupCreateCommand command = request.toCommand();
        PickupCreateResult result = pickupService.createPickup(command, vin);

        URI location = URI.create(PICKUPS_PATH + "/" + result.pickupId());
        return ResponseEntity.created(location)
                .body(PickupCreateResponse.create(result.pickupId(), result.invitationWebURL()));
    }

    @GetPickupDocs
    @GetMapping("/{pickupId}")
    public GetPickupResponse getPickup(
            @CookieValue(name = ACCESS_TOKEN_COOKIE, required = false) String accessToken,
            @RequestHeader(value = VIN, required = false) String vin,
            @PathVariable("pickupId") Long pickupId) {

        boolean hasVin = StringUtils.hasText(vin);
        boolean hasAccessToken = StringUtils.hasText(accessToken);

        boolean hasExactlyOneCredential = hasVin ^ hasAccessToken;

        if (!hasExactlyOneCredential) {
            throw new PickupException(PickupErrorCode.INVALID_PICKUP_CREDENTIALS);
        }

        GetPickupCommand command = new GetPickupCommand(pickupId);
        GetPickupResult result = hasVin
                ? pickupService.getPickupForVehicle(command, vin)
                : pickupService.getPickupForPassenger(command, accessToken);

        return GetPickupResponse.from(result);
    }
}
