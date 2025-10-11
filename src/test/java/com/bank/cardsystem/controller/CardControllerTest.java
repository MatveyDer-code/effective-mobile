package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.service.CardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CardController.class)
@AutoConfigureMockMvc(addFilters = false)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    private CardDto card1, card2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        card1 = new CardDto("1111-2222-3333-4444", "alice", new BigDecimal("5000"), "ACTIVE");
        card2 = new CardDto("5555-6666-7777-8888", "alice", new BigDecimal("15000"), "ACTIVE");
    }

    @Test
    void shouldReturnCardsForUser() throws Exception {
        when(cardService.getCardsByUserId(1L)).thenReturn(List.of(card1, card2));

        mockMvc.perform(get("/api/cards")
                        .param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].number").value("1111-2222-3333-4444"))
                .andExpect(jsonPath("$[1].number").value("5555-6666-7777-8888"));
    }

    @Test
    void shouldReturnCardByNumber() throws Exception {
        when(cardService.getCardByNumberDto("1111-2222-3333-4444")).thenReturn(card1);

        mockMvc.perform(get("/api/cards/1111-2222-3333-4444"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("alice"));
    }
}