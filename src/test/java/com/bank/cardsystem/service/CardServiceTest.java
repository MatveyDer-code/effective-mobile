package com.bank.cardsystem.service;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.repository.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardService cardService;

    private User user;
    private Card card;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        user = new User();
        user.setId(1L);
        user.setUsername("bob");

        card = new Card();
        card.setId(1L);
        card.setOwner("bob");
        card.setNumber("1234-5678-9012-3456");
        card.setExpiry(LocalDate.of(2030, 12, 31));
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(BigDecimal.valueOf(5000));
        card.setUser(user);
    }

    @Test
    void shouldReturnCardsByUser() {
        // Подготавливаем пользователя и карту
        User testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("bob");

        Card card = new Card();
        card.setId(1L);
        card.setOwner("bob");
        card.setNumber("1111-2222-3333-4444");
        card.setUser(testUser);

        when(cardRepository.findByUser(argThat(u -> u.getId().equals(1L))))
                .thenReturn(List.of(card));

        List<Card> cards = cardService.getCardsByUserId(1L);

        assertThat(cards)
                .hasSize(1)
                .allSatisfy(c -> {
                    assertThat(c.getOwner()).isEqualTo("bob");
                    assertThat(c.getNumber()).isEqualTo("1111-2222-3333-4444");
                });

        verify(cardRepository, times(1))
                .findByUser(argThat(u -> u.getId().equals(1L)));
    }

    @Test
    void shouldThrowWhenCardNotFound() {
        when(cardRepository.findByNumber("0000")).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class, () -> cardService.getCardByNumber("0000"));
    }

    @Test
    void shouldUpdateCardBalance() {
        when(cardRepository.findByNumber(card.getNumber())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        Card updated = cardService.updateBalance(card.getNumber(), BigDecimal.valueOf(2000));

        assertThat(updated.getBalance()).isEqualTo(BigDecimal.valueOf(7000));
        verify(cardRepository).save(updated);
    }
}