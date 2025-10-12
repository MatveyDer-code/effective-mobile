package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.util.EncryptionUtil;
import org.junit.jupiter.api.*;
import com.bank.cardsystem.exception.DifferentUserTransferException;
import com.bank.cardsystem.exception.InsufficientFundsException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.MockedStatic;

import org.junit.jupiter.api.function.Executable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardService cardService;

    private User user;
    private Card card;

    private static MockedStatic<EncryptionUtil> encryptionMock;

    @BeforeAll
    static void initStaticMock() {
        encryptionMock = mockStatic(EncryptionUtil.class);
        encryptionMock.when(() -> EncryptionUtil.encrypt(anyString())).thenAnswer(inv -> inv.getArgument(0));
        encryptionMock.when(() -> EncryptionUtil.decrypt(anyString())).thenAnswer(inv -> inv.getArgument(0));
    }

    @AfterAll
    static void closeStaticMock() {
        encryptionMock.close();
    }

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
        when(cardRepository.findByUser(any(User.class))).thenReturn(List.of(card));

        List<CardDto> cards = cardService.getCardsByUserId(user.getId());

        assertThat(cards)
                .hasSize(1)
                .allSatisfy(c -> {
                    assertThat(c.owner()).isEqualTo("bob");
                    assertThat(c.number()).endsWith("3456");
                });

        verify(cardRepository).findByUser(any(User.class));
    }

    @Test
    void shouldUpdateCardBalance() {
        when(cardRepository.findByNumber(anyString())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        CardDto updated = cardService.updateBalance(card.getNumber(), BigDecimal.valueOf(2000));

        verify(cardRepository).save(argThat(c ->
                c.getBalance().equals(BigDecimal.valueOf(7000))
        ));
        assertThat(updated.balance()).isEqualTo(BigDecimal.valueOf(7000));
    }

    @Test
    void shouldThrowIfCardNotFoundOnUpdate() {
        when(cardRepository.findByNumber(anyString())).thenReturn(Optional.empty());

        Executable updateCall = () ->
                cardService.updateBalance("9999", BigDecimal.valueOf(1000));

        assertThrows(CardNotFoundException.class, updateCall);
    }

    @Test
    void shouldTransferBetweenUserCards() {
        Card from = new Card();
        from.setNumber("1111222233334444");
        from.setUser(user);
        from.setBalance(BigDecimal.valueOf(5000));

        Card to = new Card();
        to.setNumber("5555666677778888");
        to.setUser(user);
        to.setBalance(BigDecimal.valueOf(1000));

        when(cardRepository.findByNumber(anyString()))
                .thenAnswer(inv -> {
                    String num = inv.getArgument(0);
                    return num.contains("1111") ? Optional.of(from) : Optional.of(to);
                });

        cardService.transfer(new CardTransferRequest("1111222233334444", "5555666677778888", BigDecimal.valueOf(2000)));

        verify(cardRepository).save(argThat(c ->
                c.getNumber().equals("1111222233334444") && c.getBalance().equals(BigDecimal.valueOf(3000))
        ));
        verify(cardRepository).save(argThat(c ->
                c.getNumber().equals("5555666677778888") && c.getBalance().equals(BigDecimal.valueOf(3000))
        ));
    }

    @Test
    void shouldThrowIfCardsBelongToDifferentUsers() {
        User otherUser = new User();
        otherUser.setId(2L);
        otherUser.setUsername("alice");

        Card from = new Card();
        from.setNumber("1111222233334444");
        from.setUser(user);
        from.setBalance(BigDecimal.valueOf(5000));

        Card to = new Card();
        to.setNumber("5555666677778888");
        to.setUser(otherUser);
        to.setBalance(BigDecimal.valueOf(1000));

        when(cardRepository.findByNumber(anyString()))
                .thenAnswer(inv -> {
                    String num = inv.getArgument(0);
                    return num.contains("1111") ? Optional.of(from) : Optional.of(to);
                });

        Executable transferCall = () -> cardService.transfer(
                new CardTransferRequest("1111222233334444", "5555666677778888", BigDecimal.valueOf(2000))
        );

        assertThrows(DifferentUserTransferException.class, transferCall);
    }

    @Test
    void shouldThrowIfInsufficientFunds() {
        Card from = new Card();
        from.setNumber("1111222233334444");
        from.setUser(user);
        from.setBalance(BigDecimal.valueOf(1000));

        Card to = new Card();
        to.setNumber("5555666677778888");
        to.setUser(user);
        to.setBalance(BigDecimal.valueOf(5000));

        when(cardRepository.findByNumber(anyString()))
                .thenAnswer(inv -> {
                    String num = inv.getArgument(0);
                    return num.contains("1111") ? Optional.of(from) : Optional.of(to);
                });

        Executable transferCall = () ->
                cardService.transfer(new CardTransferRequest(
                        "1111222233334444",
                        "5555666677778888",
                        BigDecimal.valueOf(2000)
                ));

        assertThrows(InsufficientFundsException.class, transferCall);
    }

    @Test
    void shouldSaveCardAndReturnSavedEntity() {
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        Card saved = cardService.saveCard(card);

        verify(cardRepository).save(any(Card.class));
        assertThat(saved.getOwner()).isEqualTo(card.getOwner());
        assertThat(saved.getBalance()).isEqualTo(card.getBalance());
        assertThat(saved.getUser()).isEqualTo(card.getUser());
    }
}