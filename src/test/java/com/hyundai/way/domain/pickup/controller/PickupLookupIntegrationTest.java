package com.hyundai.way.domain.pickup.controller;

import com.hyundai.way.domain.vehicle.domain.Vehicle;
import com.hyundai.way.domain.vehicle.repository.VehicleRepository;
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

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.util.UUID;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@SpringBootTest(properties = "way.pickup.invitation-web-base-url=https://passenger.example.test")
@AutoConfigureMockMvc
class PickupLookupIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Test
    @DisplayName("생성과 초대 교환 성공 응답의 OpenAPI 픽업 ID는 integer/int64다.")
    void documentPickupIdAsInt64() throws Exception {
        String createResponse = "$.paths['/api/v1/pickups'].post.responses['201'].content['application/json']";
        String exchangeResponse = "$.paths['/api/v1/pickups/invitations/exchange'].post.responses['200'].content['application/json']";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(createResponse + ".schema['$ref']").value("#/components/schemas/PickupCreateResponse"))
                .andExpect(jsonPath(exchangeResponse + ".schema['$ref']").value("#/components/schemas/ExchangeInvitationResponse"))
                .andExpect(jsonPath("$.components.schemas.PickupCreateResponse.properties.pickupId.type").value("integer"))
                .andExpect(jsonPath("$.components.schemas.PickupCreateResponse.properties.pickupId.format").value("int64"))
                .andExpect(jsonPath("$.components.schemas.ExchangeInvitationResponse.properties.pickupId.type").value("integer"))
                .andExpect(jsonPath("$.components.schemas.ExchangeInvitationResponse.properties.pickupId.format").value("int64"))
                .andExpect(jsonPath(exchangeResponse + ".examples['최초 교환'].value.pickupId", is(123)))
                .andExpect(jsonPath(exchangeResponse + ".examples['동승자 재진입'].value.pickupId", is(123)));
    }

    @Test
    @DisplayName("픽업 생성 직후 차량 번호와 전화번호 조회 ")
    void getVehicleNumberAndPhoneNumberAfterCreation() throws Exception {
        //given
        String vin = getVin();

        //when
        vehicleRepository.saveAndFlush(Vehicle.create(vin));

        //then
        var createdResponse = mockMvc.perform(post("/api/v1/pickups")
                        .header("VIN", vin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "requestId": "pickup-lookup-test",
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
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        long pickupId = readPickupId(createdResponse);
        assertThat(createdResponse.getHeader(HttpHeaders.LOCATION)).isEqualTo("/api/v1/pickups/" + pickupId);

        mockMvc.perform(get("/api/v1/pickups/{pickupId}", pickupId).header("VIN", vin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.phoneNumber").value("010-0000-0000"));
    }

    @Test
    @DisplayName("생성 재시도와 동승자 재진입에서 같은 정수 ID를 반환하고 그 ID로 조회할 수 있다.")
    void keepPickupIdAcrossCreateRetryAndPassengerReentry() throws Exception {
        //given
        String vin = getVin();
        vehicleRepository.saveAndFlush(Vehicle.create(vin));

        //when
        var createPickupRequest = post("/api/v1/pickups")
                .header("VIN", vin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "requestId": "passenger-lookup-test",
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
                        """);
        var createdResponse = mockMvc.perform(createPickupRequest)
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        long createdPickupId = readPickupId(createdResponse);
        String invitationWebUrl = JsonPath.read(createdResponse.getContentAsString(), "$.invitationWebURL");

        var retriedResponse = mockMvc.perform(createPickupRequest)
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, "/api/v1/pickups/" + createdPickupId))
                .andExpect(jsonPath("$.invitationWebURL").value(invitationWebUrl))
                .andReturn().getResponse();
        assertThat(readPickupId(retriedResponse)).isEqualTo(createdPickupId);

        String fragment = URI.create(invitationWebUrl).getFragment();
        assertThat(fragment).startsWith("code=");
        String participationCode = fragment.substring("code=".length());
        String exchangeBody = """
                {"participationCode": "%s"}
                """.formatted(participationCode);

        var exchangedResponse = mockMvc.perform(post("/api/v1/pickups/invitations/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(exchangeBody))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(ACCESS_TOKEN_COOKIE))
                .andReturn().getResponse();
        long exchangedPickupId = readPickupId(exchangedResponse);
        assertThat(exchangedPickupId).isEqualTo(createdPickupId);
        Cookie accessTokenCookie = exchangedResponse.getCookie(ACCESS_TOKEN_COOKIE);

        var reentryResponse = mockMvc.perform(post("/api/v1/pickups/invitations/exchange")
                        .cookie(accessTokenCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(exchangeBody))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andReturn().getResponse();
        long reentryPickupId = readPickupId(reentryResponse);
        assertThat(reentryPickupId).isEqualTo(exchangedPickupId);

        //then
        mockMvc.perform(get("/api/v1/pickups/{pickupId}", exchangedPickupId).cookie(accessTokenCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.name").value("테스트 동승자"));
    }

    private long readPickupId(MockHttpServletResponse response) throws UnsupportedEncodingException {
        Object pickupId = JsonPath.read(response.getContentAsString(), "$.pickupId");
        assertThat(pickupId).isInstanceOfAny(Integer.class, Long.class);
        return ((Number) pickupId).longValue();
    }

    private String getVin() {
        String vin = UUID.randomUUID().toString();
        return vin;
    }

}
