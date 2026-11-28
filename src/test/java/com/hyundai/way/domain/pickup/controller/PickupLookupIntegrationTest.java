package com.hyundai.way.domain.pickup.controller;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(properties = "way.pickup.invitation-web-base-url=https://passenger.example.test")
@AutoConfigureMockMvc
class PickupLookupIntegrationTest {


}
