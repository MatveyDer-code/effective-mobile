package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.util.CardMaskUtil;
import com.bank.cardsystem.util.EncryptionUtil;
import com.bank.cardsystem.exception.DifferentUserTransferException;
import com.bank.cardsystem.exception.InsufficientFundsException;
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
        card.setNumber("1234567890123456");
        card.setExpiry(LocalDate.of(2030, 12, 31));
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(BigDecimal.valueOf(5000));
        card.setUser(user);
    }

    @Test
    void shouldReturnCardsByUser() {
        User testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("bob");

        Card card = new Card();
        card.setId(1L);
        card.setOwner("bob");
        card.setNumber("1111222233334444");
        card.setUser(testUser);
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(BigDecimal.valueOf(5000));

        when(cardRepository.findByUser(argThat(u -> u.getId().equals(1L))))
                .thenReturn(List.of(card));

        List<CardDto> cards = cardService.getCardsByUserId(1L);

        assertThat(cards)
                .hasSize(1)
                .allSatisfy(c -> {
                    assertThat(c.owner()).isEqualTo("bob");
                    assertThat(c.number()).isEqualTo(CardMaskUtil.maskNumber(card.getNumber()));
                });

        verify(cardRepository, times(1))
                .findByUser(argThat(u -> u.getId().equals(1L)));
    }

    @Test
    void shouldThrowWhenCardNotFound() {
        when(cardRepository.findByNumber(anyString())).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class, () -> cardService.getCardByNumberDto("0000"));
    }

    @Test
    void shouldUpdateCardBalance() {
        when(cardRepository.findByNumber(anyString())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> {
            Card c = inv.getArgument(0);
            c.setNumber(EncryptionUtil.encrypt(c.getNumber()));
            return c;
        });

        CardDto updated = cardService.updateBalance(card.getNumber(), BigDecimal.valueOf(2000));

        assertThat(updated.balance()).isEqualTo(BigDecimal.valueOf(7000));
        assertThat(updated.number()).isEqualTo(CardMaskUtil.maskNumber(card.getNumber()));

        verify(cardRepository).save(argThat(c -> c.getBalance().equals(BigDecimal.valueOf(7000))));
    }

    @Test
    void transferShouldTransferMoneyBetweenUserCards() {
        User bob = new User();
        bob.setId(1L);
        bob.setUsername("Bob");

        Card fromCard = new Card(1L, "1111", "Bob", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("1000.00"), bob);
        Card toCard   = new Card(2L, "2222", "Bob", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("500.00"), bob);

        when(cardRepository.findByNumber(anyString())).thenAnswer(invocation -> {
            String encryptedNumber = invocation.getArgument(0);
            String decrypted = EncryptionUtil.decrypt(encryptedNumber);
            if (decrypted.equals("1111")) return Optional.of(fromCard);
            if (decrypted.equals("2222")) return Optional.of(toCard);
            return Optional.empty();
        });
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        cardService.transfer(new CardTransferRequest("1111", "2222", new BigDecimal("300.00")));

        assertThat(fromCard.getBalance()).isEqualTo(new BigDecimal("700.00"));
        assertThat(toCard.getBalance()).isEqualTo(new BigDecimal("800.00"));
        verify(cardRepository, times(2)).save(any(Card.class));
    }

    @Test
    void transferShouldThrowWhenCardsBelongToDifferentUsers() {
        User bob = new User();
        bob.setId(1L);
        bob.setUsername("Bob");

        User alice = new User();
        alice.setId(2L);
        alice.setUsername("Alice");

        Card fromCard = new Card(1L, "1111", "Bob", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("1000.00"), bob);
        Card toCard   = new Card(2L, "2222", "Alice", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("500.00"), alice);

        when(cardRepository.findByNumber(anyString())).thenAnswer(invocation -> {
            String encryptedNumber = invocation.getArgument(0);
            String decrypted = EncryptionUtil.decrypt(encryptedNumber);
            if (decrypted.equals("1111")) return Optional.of(fromCard);
            if (decrypted.equals("2222")) return Optional.of(toCard);
            return Optional.empty();
        });

        assertThrows(DifferentUserTransferException.class, () ->
                cardService.transfer(new CardTransferRequest("1111", "2222", new BigDecimal("300.00")))
        );

        verify(cardRepository, never()).save(any(Card.class));
    }

    @Test
    void transferShouldThrowWhenNotEnoughBalance() {
        User bob = new User();
        bob.setId(1L);
        bob.setUsername("Bob");

        Card fromCard = new Card(1L, "1111", "Bob", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("100.00"), bob);
        Card toCard   = new Card(2L, "2222", "Bob", LocalDate.now(), CardStatus.ACTIVE, new BigDecimal("500.00"), bob);

        when(cardRepository.findByNumber(anyString())).thenAnswer(invocation -> {
            String encryptedNumber = invocation.getArgument(0);
            String decrypted = EncryptionUtil.decrypt(encryptedNumber);
            if (decrypted.equals("1111")) return Optional.of(fromCard);
            if (decrypted.equals("2222")) return Optional.of(toCard);
            return Optional.empty();
        });

        assertThrows(InsufficientFundsException.class, () ->
                cardService.transfer(new CardTransferRequest("1111", "2222", new BigDecimal("300.00")))
        );

        verify(cardRepository, never()).save(any(Card.class));
    }
}