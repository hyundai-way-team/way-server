package com.hyundai.way.domain.pickup.controller;

import com.hyundai.way.domain.pickup.domain.Location;
import com.hyundai.way.domain.pickup.domain.PickupStatus;
import com.hyundai.way.domain.pickup.dto.request.GetPickupCommand;
import com.hyundai.way.domain.pickup.dto.request.PickupCreateCommand;
import com.hyundai.way.domain.pickup.dto.response.GetPickupResult;
import com.hyundai.way.domain.pickup.dto.response.PickupCreateResult;
import com.hyundai.way.domain.pickup.service.PickupService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PickupController.class)
class PickupControllerTests {

    private static final Long PICKUP_ID = 2_147_483_648L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PickupService pickupService;

    @Test
    void returnsCreatedLocationAndInt64PickupId() throws Exception {
        var command = new PickupCreateCommand("request-1", "12가 3456",
                "테스트 동승자", null, Location.create("테스트 장소", 90.0, -180.0), null);
        String invitationUrl = "https://example.test/p/join#code=sample";
        when(pickupService.createPickupWithInvitation(command))
                .thenReturn(new PickupCreateResult(PICKUP_ID, invitationUrl));

        mockMvc.perform(post("/api/v1/pickups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requestId": "request-1",
                                  "vehicleNumber": "12가 3456",
                                  "passenger": {"name": "테스트 동승자"},
                                  "pickupLocation": {"address": "테스트 장소", "latitude": 90, "longitude": -180}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/v1/pickups/" + PICKUP_ID))
                .andExpect(jsonPath("$.pickupId", is(PICKUP_ID)))
                .andExpect(jsonPath("$.invitationWebURL").value(invitationUrl));
    }

    @Test
    @DisplayName("동승자 쿠키로 픽업을 조회한다.")
    void getPickupForPassengerCookie() throws Exception {
        //given
        GetPickupCommand command = new GetPickupCommand(PICKUP_ID);
        String accessToken = "passenger-token";
        GetPickupResult result = new GetPickupResult(PickupStatus.MOVING, null, null,
                Location.create("테스트 장소", 37.5, 127.0),
                "테스트 동승자", null, null);

        //when
        when(pickupService.getPickupForPassenger(command, accessToken)).thenReturn(result);

        //then
        mockMvc.perform(get("/api/v1/pickups/{pickupId}", PICKUP_ID)
                        .cookie(new Cookie(ACCESS_TOKEN_COOKIE, accessToken)))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                    {
                      "status": "MOVING",
                      "remainingWaitMs": null,
                      "vehicleNumber": null,
                      "pickupLocation": {
                        "address": "테스트 장소",
                        "latitude": 37.5,
                        "longitude": 127.0
                      },
                      "passenger": {"name": "테스트 동승자", "phoneNumber": null},
                      "destination": null
                    }
                    """, JsonCompareMode.STRICT));

    }

    @Test
    void rejectsMissingPassengerBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/pickups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requestId": "request-1",
                                  "pickupLocation": {"address": "테스트 장소", "latitude": 37.5, "longitude": 127.0}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("passenger"));

        verifyNoInteractions(pickupService);
    }

    @Test
    void returnsFieldPathsForInvalidNestedValues() throws Exception {
        mockMvc.perform(post("/api/v1/pickups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requestId": "request-1",
                                  "passenger": {"name": " "},
                                  "pickupLocation": {"address": " ", "latitude": 90.1, "longitude": -180.1}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(
                        "passenger.name", "pickupLocation.address", "pickupLocation.latitude", "pickupLocation.longitude")));

        verifyNoInteractions(pickupService);
    }
}
