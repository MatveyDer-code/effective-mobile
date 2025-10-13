package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.service.CardService;
import com.bank.cardsystem.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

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

    private CardDto card1, card2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        card1 = new CardDto("**** **** **** 4444", "alice", new BigDecimal("5000"), "ACTIVE");
        card2 = new CardDto("**** **** **** 8888", "alice", new BigDecimal("15000"), "ACTIVE");
    }

    @Test
    void shouldReturnCardsForUser() throws Exception {
        when(cardService.getCardsByUserId(1L)).thenReturn(List.of(card1, card2));

        mockMvc.perform(get("/api/cards").param("userId", "1"))
                .andExpect(status().isOk()) // проверяем статус 200 OK
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].number").value("**** **** **** 4444"))
                .andExpect(jsonPath("$[1].number").value("**** **** **** 8888"))
                .andExpect(jsonPath("$[0].owner").value("alice"))
                .andExpect(jsonPath("$[1].owner").value("alice"));
    }

    @Test
    void shouldReturnNoContentWhenUserHasNoCards() throws Exception {
        when(cardService.getCardsByUserId(2L)).thenReturn(List.of());

        mockMvc.perform(get("/api/cards").param("userId", "2"))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnCardByNumber() throws Exception {
        when(cardService.getCardByNumberDto("**** **** **** 4444")).thenReturn(card1);

        mockMvc.perform(get("/api/cards/**** **** **** 4444"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("alice"))
                .andExpect(jsonPath("$.number").value("**** **** **** 4444"));
    }

    @Test
    void shouldReturnNotFoundForUnknownCard() throws Exception {
        when(cardService.getCardByNumberDto("9999999999999999"))
                .thenThrow(new CardNotFoundException("Card not found"));

        mockMvc.perform(get("/api/cards/9999999999999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldDeleteCardSuccessfully() throws Exception {
        String cardNumber = "1111222233334444";

        doNothing().when(cardService).deleteCard(cardNumber);

        mockMvc.perform(delete("/api/cards/{number}", cardNumber)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(cardService, times(1)).deleteCard(cardNumber);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonexistentCard() throws Exception {
        String cardNumber = "5555666677778888";

        doThrow(new CardNotFoundException("Card not found"))
                .when(cardService).deleteCard(cardNumber);

        mockMvc.perform(delete("/api/cards/{number}", cardNumber)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(cardService, times(1)).deleteCard(cardNumber);
    }

    @Test
    void shouldBlockCardSuccessfully() throws Exception {
        doNothing().when(cardService).blockCard("1111222233334444");

        mockMvc.perform(patch("/api/cards/1111222233334444/block"))
                .andExpect(status().isOk());

        verify(cardService).blockCard("1111222233334444");
    }

    @Test
    void shouldActivateCardSuccessfully() throws Exception {
        doNothing().when(cardService).activateCard("1111222233334444");

        mockMvc.perform(patch("/api/cards/1111222233334444/activate"))
                .andExpect(status().isOk());

        verify(cardService).activateCard("1111222233334444");
    }
}