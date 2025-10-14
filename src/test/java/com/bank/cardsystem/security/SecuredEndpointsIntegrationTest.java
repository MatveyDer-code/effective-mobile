package com.bank.cardsystem.security;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.service.UserService;
import com.bank.cardsystem.util.EncryptionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class SecuredEndpointsIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:14")
            .withDatabaseName("cardsdb")
            .withUsername("app")
            .withPassword("apppassword");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    ObjectMapper objectMapper;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        User bob = User.builder()
                .username("bob")
                .password("password")
                .role(Role.USER)
                .build();
        bob = userRepository.saveAndFlush(bob);

        User admin = User.builder()
                .username("admin")
                .password("password")
                .role(Role.ADMIN)
                .build();
        admin = userRepository.saveAndFlush(admin);

        Card c1 = Card.builder()
                .number(EncryptionUtil.encrypt("1111222233334444"))
                .numberHash(DigestUtils.sha256Hex("1111222233334444"))
                .owner(bob.getUsername())
                .balance(BigDecimal.valueOf(5000))
                .status(CardStatus.ACTIVE)
                .expiry(LocalDate.of(2030, 12, 31))
                .user(bob)
                .build();
        cardRepository.saveAndFlush(c1);

        Card c2 = Card.builder()
                .number(EncryptionUtil.encrypt("5555666677778888"))
                .numberHash(DigestUtils.sha256Hex("5555666677778888"))
                .owner(bob.getUsername())
                .balance(BigDecimal.valueOf(5000))
                .status(CardStatus.ACTIVE)
                .expiry(LocalDate.of(2030, 12, 31))
                .user(bob)
                .build();
        cardRepository.saveAndFlush(c2);

        userToken = jwtUtil.generateToken(bob.getUsername());
        adminToken = jwtUtil.generateToken(admin.getUsername());
    }

    @Test
    void shouldAllowUserToAccessOwnCards() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/cards"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequestWithInvalidToken() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer invalidtoken"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/cards/1111222233334444/block"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/cards/1111222233334444"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowUserToPerformTransfer() throws Exception {
        String transferJson = """
        {"fromCard":"1111222233334444","toCard":"5555666677778888","amount":100}
    """;
        System.out.println("Cards " + cardRepository.findAll());
        mockMvc.perform(post("/api/cards/transfer")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isOk());

        Card from = cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444")).get();
        Card to = cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888")).get();

        assertThat(from.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(4900));
        assertThat(to.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(5100));
    }

    @Test
    void shouldForbidUserFromBlockingCard() throws Exception {
        mockMvc.perform(patch("/api/cards/1111222233334444/block")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToBlockCard() throws Exception {
        mockMvc.perform(patch("/api/cards/1111222233334444/block")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidUserFromActivatingCard() throws Exception {
        mockMvc.perform(patch("/api/cards/1111222233334444/activate")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToActivateCard() throws Exception {
        Card card = cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444")).get();
        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
        mockMvc.perform(patch("/api/cards/1111222233334444/activate")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidUserFromDeletingCard() throws Exception {
        mockMvc.perform(delete("/api/cards/1111222233334444")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToDeleteCard() throws Exception {
        mockMvc.perform(delete("/api/cards/1111222233334444")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminCanCreateCard() throws Exception {
        Card newCard = new Card();
        newCard.setNumber("1234567812345678");
        newCard.setOwner("bob");
        newCard.setBalance(BigDecimal.valueOf(1000));
        newCard.setStatus(CardStatus.ACTIVE);
        newCard.setExpiry(LocalDate.of(2030, 12, 31));

        String cardJson = objectMapper.writeValueAsString(newCard);

        mockMvc.perform(post("/api/cards")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cardJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.owner").value("bob"))
                .andExpect(jsonPath("$.balance").value(1000))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.number").exists());
    }
}