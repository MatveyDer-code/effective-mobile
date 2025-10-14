package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.exception.DifferentUserTransferException;
import com.bank.cardsystem.exception.InsufficientFundsException;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.util.EncryptionUtil;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.function.Executable;
import org.mockito.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CardService cardService;

    private User user;
    private Card card;
    private Card secondCard;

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

        card = Card.builder()
                .id(1L)
                .number("1234567890123456")
                .numberHash(DigestUtils.sha256Hex("1234567890123456"))
                .owner("bob")
                .expiry(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(5000))
                .user(user)
                .build();

        secondCard = Card.builder()
                .id(2L)
                .number("9876543210987654")
                .numberHash(DigestUtils.sha256Hex("9876543210987654"))
                .owner("bob")
                .expiry(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(3000))
                .user(user)
                .build();

        User alice = User.builder()
                .id(2L)
                .username("alice")
                .password("secret")
                .role(Role.USER)
                .build();
        Card aliceCard = Card.builder()
                .id(3L)
                .number("5555666677778888")
                .numberHash(DigestUtils.sha256Hex("5555666677778888"))
                .owner("alice")
                .expiry(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(BigDecimal.valueOf(2000))
                .user(alice)
                .build();

        SecurityContext context = mock(SecurityContext.class);
        when(context.getAuthentication()).thenReturn(new UsernamePasswordAuthenticationToken("bob", "password"));
        SecurityContextHolder.setContext(context);

        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(user));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));

        when(cardRepository.findByUser(user)).thenReturn(List.of(card, secondCard));
        when(cardRepository.findByUser(alice)).thenReturn(List.of(aliceCard));
    }

    @Test
    void shouldFreezeCardSuccessfully() {
        User user = new User();
        user.setId(1L);
        user.setUsername("bob");

        Card card = new Card();
        card.setNumber("1234567890123456");
        card.setNumberHash(DigestUtils.sha256Hex("1234567890123456"));
        card.setStatus(CardStatus.ACTIVE);
        card.setUser(user);

        when(userRepository.findByUsername("bob")).thenReturn(Optional.of(user));
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1234567890123456")))
                .thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        cardService.requestFreeze("bob", "1234567890123456");

        verify(cardRepository).save(argThat(c ->
                c.getStatus() == CardStatus.FREEZED
        ));
    }

    @Test
    void testGetCardsForCurrentUser() {
        when(userRepository.findByUsername("bob")).thenReturn(java.util.Optional.of(user));
        when(cardRepository.findByUserAndNumberContaining(eq(user), eq("1234"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(card)));

        Page<CardDto> result = cardService.getCardsForCurrentUser("1234", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("bob", result.getContent().get(0).owner());
        assertEquals("**** **** **** 3456", result.getContent().get(0).number());

        verify(cardRepository, times(1)).findByUserAndNumberContaining(eq(user), eq("1234"), any(PageRequest.class));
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
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        CardDto updated = cardService.updateBalance(card.getNumber(), BigDecimal.valueOf(2000));

        verify(cardRepository).save(argThat(c -> c.getBalance().equals(BigDecimal.valueOf(7000))));
        assertThat(updated.balance()).isEqualTo(BigDecimal.valueOf(7000));
    }

    @Test
    void shouldThrowIfCardNotFoundOnUpdate() {
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.empty());

        Executable updateCall = () -> cardService.updateBalance("9999", BigDecimal.valueOf(1000));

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

        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444"))).thenReturn(Optional.of(from));
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888"))).thenReturn(Optional.of(to));
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        cardService.transfer(user.getUsername(), new CardTransferRequest("1111222233334444", "5555666677778888", BigDecimal.valueOf(2000)));

        verify(cardRepository).save(argThat(c -> c.getNumber().equals("1111222233334444") && c.getBalance().equals(BigDecimal.valueOf(3000))));
        verify(cardRepository).save(argThat(c -> c.getNumber().equals("5555666677778888") && c.getBalance().equals(BigDecimal.valueOf(3000))));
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

        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444"))).thenReturn(Optional.of(from));
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888"))).thenReturn(Optional.of(to));

        Executable transferCall = () -> cardService.transfer(user.getUsername(),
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

        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444"))).thenReturn(Optional.of(from));
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888"))).thenReturn(Optional.of(to));

        Executable transferCall = () -> cardService.transfer(user.getUsername(),
                new CardTransferRequest("1111222233334444", "5555666677778888", BigDecimal.valueOf(2000))
        );

        assertThrows(InsufficientFundsException.class, transferCall);
    }

    @Test
    void shouldSaveCardAndReturnSavedEntity() {
        when(cardRepository.save(any(Card.class))).thenAnswer(inv -> inv.getArgument(0));

        CardDto saved = cardService.saveCard(card);

        verify(cardRepository).save(any(Card.class));
        assertThat(saved.owner()).isEqualTo(card.getOwner());
        assertThat(saved.balance()).isEqualTo(card.getBalance());
    }

    @Test
    void deleteCardExistingCardShouldDelete() {
        String cardNumber = "1111222233334444";
        String hash = DigestUtils.sha256Hex(cardNumber);
        Card card = new Card();
        card.setNumber(cardNumber);
        card.setNumberHash(hash);

        when(cardRepository.findByNumberHash(hash)).thenReturn(Optional.of(card));

        cardService.deleteCard(cardNumber);

        ArgumentCaptor<Card> captor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository, times(1)).delete(captor.capture());
        assertEquals(card, captor.getValue(), "Deleted card should match the found card");
    }

    @Test
    void deleteCardNonExistingCardShouldThrow() {
        String cardNumber = "5555666677778888";
        String hash = DigestUtils.sha256Hex(cardNumber);

        when(cardRepository.findByNumberHash(hash)).thenReturn(Optional.empty());

        CardNotFoundException ex = assertThrows(CardNotFoundException.class,
                () -> cardService.deleteCard(cardNumber));

        assertEquals("Card not found", ex.getMessage());
        verify(cardRepository, never()).delete(any());
    }

    @Test
    void shouldBlockCardSuccessfully() {
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenReturn(card);

        cardService.blockCard("1111222233334444");

        assertThat(card.getStatus()).isEqualTo(CardStatus.BLOCKED);
        verify(cardRepository).save(card);
    }

    @Test
    void shouldActivateCardSuccessfully() {
        card.setStatus(CardStatus.BLOCKED);
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.of(card));
        when(cardRepository.save(any(Card.class))).thenReturn(card);

        cardService.activateCard("1234567890123456");

        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
        verify(cardRepository).save(card);
    }

    @Test
    void shouldThrowWhenCardNotFoundOnBlock() {
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.blockCard("1234567890123456"))
                .isInstanceOf(CardNotFoundException.class)
                .hasMessage("Card not found");
    }

    @Test
    void shouldThrowWhenCardNotFoundOnActivate() {
        when(cardRepository.findByNumberHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.activateCard("1111222233334444"))
                .isInstanceOf(CardNotFoundException.class);
    }

    @Test
    void shouldReturnCardsByUsername() {
        when(cardRepository.findByUser(any(User.class))).thenReturn(List.of(card));

        List<CardDto> cards = cardService.getCardsByUsername("bob");

        assertThat(cards)
                .hasSize(1)
                .allSatisfy(c -> {
                    assertThat(c.owner()).isEqualTo("bob");
                    assertThat(c.number()).endsWith("3456");
                });

        verify(cardRepository).findByUser(any(User.class));
    }

    @Test
    void shouldReturnCardByNumberForUser() {
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1234567890123456")))
                .thenReturn(Optional.of(card));

        CardDto dto = cardService.getCardByNumberForUser("1234567890123456", "bob");

        assertThat(dto).isNotNull();
        assertThat(dto.owner()).isEqualTo("bob");
        assertThat(dto.number()).isEqualTo("**** **** **** 3456");
    }

    @Test
    void shouldThrowWhenCardDoesNotBelongToUser() {
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("1234567890123456")))
                .thenReturn(Optional.of(card));

        assertThatThrownBy(() -> cardService.getCardByNumberForUser("1234567890123456", "alice"))
                .isInstanceOf(SecurityException.class)
                .hasMessage("Доступ к чужой карте запрещён");
    }

    @Test
    void shouldThrowWhenCardNotFoundByNumberForUser() {
        when(cardRepository.findByNumberHash(DigestUtils.sha256Hex("9999999999999999")))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.getCardByNumberForUser("9999999999999999", "bob"))
                .isInstanceOf(CardNotFoundException.class)
                .hasMessage("Card not found");
    }

    @Test
    void shouldReturnAllCardsForAdmin() {
        when(cardRepository.findAll()).thenReturn(List.of(card, secondCard));

        List<CardDto> cards = cardService.getAllCardsForAdmin();

        assertThat(cards).hasSize(2);
        assertThat(cards).extracting("owner").containsExactlyInAnyOrder("bob", "bob");
    }

    @Test
    void shouldReturnEmptyListIfNoCards() {
        when(cardRepository.findAll()).thenReturn(List.of());

        List<CardDto> cards = cardService.getAllCardsForAdmin();

        assertThat(cards).isEmpty();
    }
}