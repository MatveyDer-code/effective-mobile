package com.bank.cardsystem.security;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.service.UserService;
import com.bank.cardsystem.util.EncryptionUtil;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        // Создаем пользователя bob, если его нет
        User bob = userRepository.findByUsername("bob").orElseGet(() -> {
            User u = new User();
            u.setUsername("bob");
            u.setPassword("password");
            u.setRole(Role.USER);
            return userRepository.save(u);
        });

        // Карта 1
        if (cardRepository.findByNumberHash(DigestUtils.sha256Hex("1111222233334444")).isEmpty()) {
            Card c1 = new Card();
            c1.setNumber(EncryptionUtil.encrypt("1111222233334444"));
            c1.setNumberHash(DigestUtils.sha256Hex("1111222233334444"));
            c1.setOwner("bob");
            c1.setBalance(BigDecimal.valueOf(5000));
            c1.setStatus(CardStatus.ACTIVE);
            c1.setExpiry(LocalDate.of(2030, 12, 31));
            c1.setUser(bob);
            cardRepository.save(c1);
        }

        // Карта 2
        if (cardRepository.findByNumberHash(DigestUtils.sha256Hex("5555666677778888")).isEmpty()) {
            Card c2 = new Card();
            c2.setNumber(EncryptionUtil.encrypt("5555666677778888"));
            c2.setNumberHash(DigestUtils.sha256Hex("5555666677778888"));
            c2.setOwner("bob");
            c2.setBalance(BigDecimal.valueOf(5000));
            c2.setStatus(CardStatus.ACTIVE);
            c2.setExpiry(LocalDate.of(2030, 12, 31));
            c2.setUser(bob);
            cardRepository.save(c2);
        }

        // Создаем admin
        User admin = userRepository.findByUsername("admin").orElseGet(() -> {
            User a = new User();
            a.setUsername("admin");
            a.setPassword("password");
            a.setRole(Role.ADMIN);
            return userRepository.save(a);
        });

        // Генерация JWT токенов
        userToken = jwtUtil.generateToken(userService.loadUserByUsername("bob").getUsername());
        adminToken = jwtUtil.generateToken(userService.loadUserByUsername("admin").getUsername());
    }

    @Test
    void shouldAllowUserToAccessOwnCards() throws Exception {
        mockMvc.perform(get("/api/cards")
                        .header("Authorization", "Bearer " + userToken)
                        .param("userId", String.valueOf(
                                userRepository.findByUsername("bob").get().getId()
                        ))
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
}