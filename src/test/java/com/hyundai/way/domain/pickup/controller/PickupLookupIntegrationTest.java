package com.hyundai.way.domain.pickup.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.UnsupportedEncodingException;
import java.net.URI;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@SpringBootTest(properties = "way.pickup.invitation-web-base-url=https://passenger.example.test")
@AutoConfigureMockMvc
class PickupLookupIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("픽업 생성 직후 차량 번호와 전화번호 조회 ")
    void getVehicleNumberAndPhoneNumberAfterCreation() throws Exception {
        var createdResponse = mockMvc.perform(createPickupRequest("pickup-lookup-test"))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        long pickupId = readPickupId(createdResponse);
        String location = createdResponse.getHeader(HttpHeaders.LOCATION);
        assertThat(location).isEqualTo("/api/v1/pickups/" + pickupId);

        var exchangedResponse = mockMvc.perform(exchangeInvitationRequest(createdResponse))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(ACCESS_TOKEN_COOKIE))
                .andReturn().getResponse();
        Cookie accessTokenCookie = exchangedResponse.getCookie(ACCESS_TOKEN_COOKIE);

        mockMvc.perform(get(location).cookie(accessTokenCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.phoneNumber").value("010-0000-0000"));
    }

    @Test
    @DisplayName("운전자 인증 연동 전에는 같은 요청 ID로 다시 요청하면 새 픽업을 생성한다.")
    void createsNewPickupOnUnauthenticatedCreateRetry() throws Exception {
        var request = createPickupRequest("pickup-retry-test");
        var createdResponse = mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        var retriedResponse = mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        assertThat(readPickupId(retriedResponse)).isNotEqualTo(readPickupId(createdResponse));
    }

    @Test
    @DisplayName("초대 교환으로 받은 access_token 쿠키만으로 픽업 조회가 가능하다.")
    void getPickupForAccessTokenOnly() throws Exception {
        var createdResponse = mockMvc.perform(createPickupRequest("passenger-lookup-test"))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        var exchangedResponse = mockMvc.perform(exchangeInvitationRequest(createdResponse))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(ACCESS_TOKEN_COOKIE))
                .andReturn().getResponse();

        long exchangedPickupId = readPickupId(exchangedResponse);
        assertThat(exchangedPickupId).isEqualTo(readPickupId(createdResponse));
        Cookie accessTokenCookie = exchangedResponse.getCookie(ACCESS_TOKEN_COOKIE);

        mockMvc.perform(get("/api/v1/pickups/{pickupId}", exchangedPickupId).cookie(accessTokenCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.name").value("테스트 동승자"));
    }

    @Test
    @DisplayName("같은 참여 코드를 기존 동승자 세션으로 다시 교환하면 최초 픽업과 동일한 정수 픽업 ID를 반환한다.")
    void returnsSamePickupIdOnPassengerReentry() throws Exception {
        var createdResponse = mockMvc.perform(createPickupRequest("passenger-reentry-test"))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        var invitationRequest = exchangeInvitationRequest(createdResponse);
        var firstExchangeResponse = mockMvc.perform(invitationRequest)
                .andExpect(status().isOk())
                .andExpect(cookie().exists(ACCESS_TOKEN_COOKIE))
                .andReturn().getResponse();

        Cookie accessTokenCookie = firstExchangeResponse.getCookie(ACCESS_TOKEN_COOKIE);

        var reentryResponse = mockMvc.perform(invitationRequest.cookie(accessTokenCookie))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(readPickupId(reentryResponse)).isEqualTo(readPickupId(firstExchangeResponse));
    }

    private MockHttpServletRequestBuilder createPickupRequest(String requestId) {
        return post("/api/v1/pickups")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "requestId": "%s",
                          "vehicleNumber": "12가 3456",
                          "passenger": {
                            "name": "테스트 동승자",
                            "phoneNumber": "010-0000-0000"
                          },
                          "pickupLocation": {
                            "address": "테스트 장소",
                            "latitude": 37.5,
                            "longitude": 127.0
                          }
                        }
                        """.formatted(requestId));
    }

    private MockHttpServletRequestBuilder exchangeInvitationRequest(MockHttpServletResponse createdResponse)
            throws UnsupportedEncodingException {
        String invitationWebUrl = JsonPath.read(createdResponse.getContentAsString(), "$.invitationWebURL");
        String fragment = URI.create(invitationWebUrl).getFragment();
        assertThat(fragment).startsWith("code=");
        String participationCode = fragment.substring("code=".length());
        return post("/api/v1/pickups/invitations/exchange")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"participationCode": "%s"}
                        """.formatted(participationCode));
    }

    private long readPickupId(MockHttpServletResponse response) throws UnsupportedEncodingException {
        Object pickupId = JsonPath.read(response.getContentAsString(), "$.pickupId");
        assertThat(pickupId).isInstanceOfAny(Integer.class, Long.class);
        return ((Number) pickupId).longValue();
    }

}
