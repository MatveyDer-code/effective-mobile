package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.service.CardService;
import com.bank.cardsystem.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTransferTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @MockitoBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    private CardTransferRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new CardTransferRequest(
                "1111-2222-3333-4444",
                "5555-6666-7777-8888",
                BigDecimal.valueOf(1000)
        );
    }

    @Test
    void shouldTransferSuccessfully() throws Exception {
        doNothing().when(cardService).transfer(any(CardTransferRequest.class));

        mockMvc.perform(post("/api/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk());

        verify(cardService).transfer(any(CardTransferRequest.class));
    }

    @Test
    void shouldReturnBadRequestForIllegalArgument() throws Exception {
        doThrow(new IllegalArgumentException("Invalid transfer data"))
                .when(cardService).transfer(any(CardTransferRequest.class));

        mockMvc.perform(post("/api/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundForUnknownCard() throws Exception {
        doThrow(new CardNotFoundException("Card not found"))
                .when(cardService).transfer(any(CardTransferRequest.class));

        mockMvc.perform(post("/api/cards/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isNotFound());
    }
}