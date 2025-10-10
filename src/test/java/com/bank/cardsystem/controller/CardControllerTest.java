package com.bank.cardsystem.controller;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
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
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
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

    private User user;
    private Card card1, card2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        user = new User();
        user.setId(1L);
        user.setUsername("alice");

        card1 = new Card();
        card1.setId(1L);
        card1.setNumber("1111-2222-3333-4444");
        card1.setOwner("alice");
        card1.setBalance(BigDecimal.valueOf(5000));
        card1.setStatus(CardStatus.ACTIVE);
        card1.setExpiry(LocalDate.of(2030, 12, 31));
        card1.setUser(user);

        card2 = new Card();
        card2.setId(2L);
        card2.setNumber("5555-6666-7777-8888");
        card2.setOwner("alice");
        card2.setBalance(BigDecimal.valueOf(15000));
        card2.setStatus(CardStatus.ACTIVE);
        card2.setExpiry(LocalDate.of(2031, 12, 31));
        card2.setUser(user);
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
        when(cardService.getCardByNumber("1111-2222-3333-4444")).thenReturn(card1);

        mockMvc.perform(get("/api/cards/1111-2222-3333-4444"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value("alice"));
    }
}