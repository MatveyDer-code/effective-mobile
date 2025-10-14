package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.security.TestUtils;
import com.bank.cardsystem.util.EncryptionUtil;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class CardControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("cardsdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private MockMvc mockMvc;

    private String userToken;
    private String adminToken;
    private User user;
    private User admin;

    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();
        cardRepository.deleteAll();

        user = userRepository.save(new User(null, "bob", "password", Role.USER, null));
        admin = userRepository.save(new User(null, "admin", "password", Role.ADMIN, null));

        userToken = TestUtils.obtainAccessToken(mockMvc, "bob", "password");
        adminToken = TestUtils.obtainAccessToken(mockMvc, "admin", "password");

        Card c1 = new Card();
        c1.setNumber(EncryptionUtil.encrypt("1111222233334444"));
        c1.setNumberHash(DigestUtils.sha256Hex("1111222233334444"));
        c1.setOwner("bob");
        c1.setBalance(BigDecimal.valueOf(5000));
        c1.setStatus(CardStatus.ACTIVE);
        c1.setExpiry(LocalDate.of(2030, 12, 31));
        c1.setUser(user);
        cardRepository.save(c1);

        Card c2 = new Card();
        c2.setNumber(EncryptionUtil.encrypt("5555666677778888"));
        c2.setNumberHash(DigestUtils.sha256Hex("5555666677778888"));
        c2.setOwner("bob");
        c2.setBalance(BigDecimal.valueOf(5000));
        c2.setStatus(CardStatus.ACTIVE);
        c2.setExpiry(LocalDate.of(2030, 12, 31));
        c2.setUser(user);
        cardRepository.save(c2);
    }

    @Test
    void userCanTransferBetweenOwnCards() {
        CardTransferRequest request = new CardTransferRequest(
                "1111222233334444",
                "5555666677778888",
                BigDecimal.valueOf(1000)
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<CardTransferRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<Void> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/cards/transfer",
                entity,
                Void.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        Card from = cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444")).get();
        Card to = cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888")).get();

        assertThat(from.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(4000));
        assertThat(to.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(6000));
    }

    @Test
    void userCannotTransferBetweenOthersCards() {
        User other = userRepository.save(new User(null, "alice", "password", Role.USER, null));
        Card otherCard = new Card();
        otherCard.setNumber("9999888877776666");
        otherCard.setNumberHash(DigestUtils.sha256Hex("9999888877776666"));
        otherCard.setOwner("alice");
        otherCard.setBalance(BigDecimal.valueOf(1000));
        otherCard.setStatus(CardStatus.ACTIVE);
        otherCard.setExpiry(LocalDate.of(2030, 12, 31));
        otherCard.setUser(other);
        cardRepository.save(otherCard);

        CardTransferRequest request = new CardTransferRequest(
                "1111222233334444",
                "9999888877776666",
                BigDecimal.valueOf(100)
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<CardTransferRequest> entity = new HttpEntity<>(request, headers);

        ResponseEntity<Void> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/cards/transfer",
                entity,
                Void.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void userCanRequestFreezeOwnCard() {
        String cardNumber = "1111222233334444";

        System.out.println("UserToken: " + userToken);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(userToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        System.out.println("Headers: " + headers);

        HttpEntity<Void> entity = new HttpEntity<>(headers);



        ResponseEntity<Void> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/cards/" + cardNumber + "/freeze",
                HttpMethod.PATCH,
                entity,
                Void.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        Card updatedCard = cardRepository.findByNumberHash(DigestUtils.sha256Hex(cardNumber)).get();
        assertThat(updatedCard.getStatus()).isEqualTo(CardStatus.FREEZED);
    }
}