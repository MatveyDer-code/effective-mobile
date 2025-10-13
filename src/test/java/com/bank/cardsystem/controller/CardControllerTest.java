package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.service.CardService;
import com.bank.cardsystem.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @MockitoBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    private CardDto card1, card2;
    private CardTransferRequest transferRequest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        card1 = new CardDto("**** **** **** 4444", "alice", new BigDecimal("5000"), "ACTIVE");
        card2 = new CardDto("**** **** **** 8888", "alice", new BigDecimal("15000"), "ACTIVE");

        transferRequest = new CardTransferRequest(
                "1111222233334444",
                "5555666677778888",
                new BigDecimal("1000")
        );
    }

    @Test
    void shouldDeleteCardSuccessfully() throws Exception {
        String cardNumber = "1111222233334444";
        doNothing().when(cardService).deleteCard(cardNumber);

        mockMvc.perform(delete("/api/cards/{number}", cardNumber)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(cardService).deleteCard(cardNumber);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonexistentCard() throws Exception {
        String cardNumber = "5555666677778888";
        doThrow(new CardNotFoundException("Card not found"))
                .when(cardService).deleteCard(cardNumber);

        mockMvc.perform(delete("/api/cards/{number}", cardNumber)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(cardService).deleteCard(cardNumber);
    }
}