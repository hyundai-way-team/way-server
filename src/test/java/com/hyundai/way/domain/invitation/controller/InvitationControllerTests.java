package com.hyundai.way.domain.invitation.controller;

import com.hyundai.way.domain.invitation.dto.request.ExchangeInvitationCommand;
import com.hyundai.way.domain.invitation.dto.response.ExchangeInvitationResult;
import com.hyundai.way.domain.invitation.service.InvitationService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static com.hyundai.way.global.security.AuthConstants.ACCESS_TOKEN_COOKIE;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InvitationController.class)
class InvitationControllerTests {

    private static final String EXCHANGE_PATH = "/api/v1/pickups/invitations/exchange";
    private static final long PICKUP_ID = 3_000_000_000L;
    private static final String PARTICIPATION_CODE = "sample-code";
    private static final String ACCESS_TOKEN = "sample-token";
    private static final String REQUEST_BODY = """
            {"participationCode": "%s"}
            """.formatted(PARTICIPATION_CODE);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InvitationService invitationService;

    @Test
    void returnsInt64PickupIdAndCookieOnFirstExchange() throws Exception {
        when(invitationService.exchangeInvitationCode(new ExchangeInvitationCommand(null, PARTICIPATION_CODE)))
                .thenReturn(ExchangeInvitationResult.firstExchange(PICKUP_ID, ACCESS_TOKEN));

        mockMvc.perform(post(EXCHANGE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pickupId", is(PICKUP_ID)))
                .andExpect(cookie().value(ACCESS_TOKEN_COOKIE, ACCESS_TOKEN));
    }

    @Test
    void returnsInt64PickupIdOnReentry() throws Exception {
        when(invitationService.exchangeInvitationCode(new ExchangeInvitationCommand(ACCESS_TOKEN, PARTICIPATION_CODE)))
                .thenReturn(ExchangeInvitationResult.reentry(PICKUP_ID));

        mockMvc.perform(post(EXCHANGE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY)
                        .cookie(new Cookie(ACCESS_TOKEN_COOKIE, ACCESS_TOKEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pickupId", is(PICKUP_ID)))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }
}
