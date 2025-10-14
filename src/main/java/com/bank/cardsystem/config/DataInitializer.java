package com.bank.cardsystem.config;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.util.EncryptionUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(Role.ADMIN);
            userRepository.save(admin);
        }

        if (userRepository.findByUsername("vasya").isEmpty()) {
            User vasya = new User();
            vasya.setUsername("vasya");
            vasya.setPassword(passwordEncoder.encode("vasya123"));
            vasya.setRole(Role.USER);
            userRepository.save(vasya);

            createCard("1111222233334444", vasya, new BigDecimal("1000"));
            createCard("5555666677778888", vasya, new BigDecimal("500"));
        }
    }

    private void createCard(String number, User user, BigDecimal balance) {
        Card card = new Card();
        card.setNumber(EncryptionUtil.encrypt(number));
        card.setNumberHash(DigestUtils.sha256Hex(number));
        card.setOwner(user.getUsername());
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(balance);
        card.setExpiry(LocalDate.now().plusYears(3));
        card.setUser(user);
        cardRepository.save(card);
    }
}