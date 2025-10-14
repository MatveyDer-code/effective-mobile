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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void adminGetAllCardsShouldReturnCards() {
        when(cardService.getAllCardsForAdmin()).thenReturn(List.of(card1, card2));

        ResponseEntity<List<CardDto>> response = new CardController(cardService).getAllCardsForAdmin();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
    }

    @Test
    void adminGetAllCardsShouldReturnNoContentIfEmpty() {
        when(cardService.getAllCardsForAdmin()).thenReturn(List.of());

        ResponseEntity<List<CardDto>> response = new CardController(cardService).getAllCardsForAdmin();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @WithMockUser(username = "bob", roles = {"USER"})
    void shouldReturnPagedCardsForCurrentUser() throws Exception {
        Page<CardDto> page = new PageImpl<>(List.of(
                new CardDto("**** **** **** 1111", "bob", new BigDecimal("1000"), "ACTIVE"),
                new CardDto("**** **** **** 2222", "bob", new BigDecimal("2000"), "ACTIVE")
        ));

        when(cardService.getCardsForCurrentUser(anyString(), anyInt(), anyInt())).thenReturn(page);

        mockMvc.perform(get("/api/cards/search")
                        .param("search", "")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].owner").value("bob"))
                .andExpect(jsonPath("$.content[1].owner").value("bob"));

        verify(cardService).getCardsForCurrentUser(anyString(), eq(0), eq(10));
    }

    @Test
    @WithMockUser(username = "bob", roles = {"USER"})
    void shouldReturnNoContentForEmptyCards() throws Exception {
        Page<CardDto> emptyPage = new PageImpl<>(List.of());

        when(cardService.getCardsForCurrentUser(anyString(), anyInt(), anyInt())).thenReturn(emptyPage);

        mockMvc.perform(get("/api/cards/search")
                        .param("search", "")
                        .param("page", "0")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(cardService).getCardsForCurrentUser(anyString(), eq(0), eq(10));
    }
}