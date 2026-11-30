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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.net.URI;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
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
    @DisplayName("픽업 생성 직후 차량 번호와 전화번호 조회 ")
    void getVehicleNumberAndPhoneNumberAfterCreation() throws Exception {
        //given
        String vin = getVin();

        //when
        vehicleRepository.saveAndFlush(Vehicle.create(vin));

        //then
        String pickupPath = mockMvc.perform(post("/api/v1/pickups")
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
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        mockMvc.perform(get(pickupPath).header("VIN", vin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.phoneNumber").value("010-0000-0000"));
    }

    @Test
    @DisplayName("초대 교환으로 받은 access_token 쿠키만으로 픽업 조회가 가능하다.")
    void getPickupForAccessTokenOnly() throws Exception {
        //given
        String vin = getVin();
        vehicleRepository.saveAndFlush(Vehicle.create(vin));

        //when
        var createdResponse = mockMvc.perform(post("/api/v1/pickups")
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
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn().getResponse();

        String pickupPath = createdResponse.getHeader(HttpHeaders.LOCATION);
        String invitationWebUrl = JsonPath.read(createdResponse.getContentAsString(), "$.invitationWebURL");

        String fragment = URI.create(invitationWebUrl).getFragment();
        assertThat(fragment).startsWith("code=");
        String participationCode = fragment.substring("code=".length());

        String accessToken = "access_token";
        Cookie accessTokenCookie = mockMvc.perform(post("/api/v1/pickups/invitations/exchange")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"participationCode": "%s"}
                                """.formatted(participationCode)))
                .andExpect(status().isOk())
                .andExpect(cookie().exists(accessToken))
                .andReturn().getResponse().getCookie(accessToken);

        //then
        mockMvc.perform(get(pickupPath).cookie(accessTokenCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MOVING"))
                .andExpect(jsonPath("$.pickupLocation.address").value("테스트 장소"))
                .andExpect(jsonPath("$.vehicleNumber").value("12가 3456"))
                .andExpect(jsonPath("$.passenger.name").value("테스트 동승자"));

    }

    private String getVin() {
        String vin = UUID.randomUUID().toString();
        return vin;
    }

}
