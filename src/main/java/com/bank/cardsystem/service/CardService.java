package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.CardStatus;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.exception.DifferentUserTransferException;
import com.bank.cardsystem.exception.InsufficientFundsException;
import com.bank.cardsystem.repository.CardRepository;
import com.bank.cardsystem.repository.UserRepository;
import com.bank.cardsystem.util.CardMaskUtil;
import com.bank.cardsystem.util.EncryptionUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.apache.commons.codec.digest.DigestUtils;
import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;

    public void requestFreeze(String username, String number) {
        log.info("Запрос заморозки карты {} пользователем {}", CardMaskUtil.maskNumber(number), username);

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Пользователь {} не найден при заморозке карты", username);
                    return new UsernameNotFoundException("User not found");
                });

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена для заморозки", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        if (!card.getUser().getId().equals(currentUser.getId())) {
            log.error("Попытка заморозить чужую карту {} пользователем {}", CardMaskUtil.maskNumber(number), username);
            throw new SecurityException("Нельзя заморозить чужую карту");
        }

        if (card.getStatus() != CardStatus.ACTIVE) {
            log.warn("Карта {} неактивна и не может быть заморожена", CardMaskUtil.maskNumber(number));
            throw new IllegalStateException("Можно заморозить только активную карту");
        }

        card.setStatus(CardStatus.FREEZED);
        cardRepository.save(card);
        log.info("Карта {} успешно заморожена", CardMaskUtil.maskNumber(number));
    }

    public Page<CardDto> getCardsForCurrentUser(String search, int page, int size) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("Получение карт для пользователя {} (search='{}', page={}, size={})", currentUsername, search, page, size);

        User currentUser = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> {
                    log.warn("Пользователь {} не найден при получении карт", currentUsername);
                    return new UsernameNotFoundException("User not found");
                });

        Pageable pageable = PageRequest.of(page, size);
        Page<Card> cardsPage = cardRepository.findByUserAndNumberContaining(currentUser, search, pageable);

        log.debug("Найдено {} карт для пользователя {}", cardsPage.getNumberOfElements(), currentUsername);
        return cardsPage.map(card -> {
            card.setNumber(EncryptionUtil.decrypt(card.getNumber()));
            return toDto(card);
        });
    }

    public List<CardDto> getAllCardsForAdmin() {
        log.info("Получение всех карт для администратора");
        List<CardDto> cards = cardRepository.findAll().stream()
                .map(this::toDto)
                .toList();
        log.debug("Найдено карт: {}", cards.size());
        return cards;
    }

    public List<CardDto> getCardsByUsername(String username) {
        log.info("Получение карт пользователя {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Пользователь {} не найден при получении карт", username);
                    return new RuntimeException("User not found");
                });

        List<CardDto> cards = cardRepository.findByUser(user).stream()
                .map(this::toDto)
                .toList();
        log.debug("Найдено {} карт для пользователя {}", cards.size(), username);
        return cards;
    }

    public CardDto getCardByNumberForUser(String number, String username) {
        log.info("Получение карты {} для пользователя {}", CardMaskUtil.maskNumber(number), username);

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        card.setNumber(EncryptionUtil.decrypt(card.getNumber()));
        CardDto dto = toDto(card);

        if (!dto.owner().equals(username)) {
            log.error("Попытка доступа к чужой карте {} пользователем {}", CardMaskUtil.maskNumber(number), username);
            throw new SecurityException("Доступ к чужой карте запрещён");
        }

        log.info("Карта {} успешно получена для пользователя {}", CardMaskUtil.maskNumber(number), username);
        return dto;
    }

    public List<CardDto> getCardsByUserId(Long userId) {
        log.info("Получение карт пользователя с ID {}", userId);
        User user = new User();
        user.setId(userId);
        List<CardDto> cards = cardRepository.findByUser(user).stream()
                .map(this::toDto)
                .toList();
        log.debug("Найдено {} карт для пользователя с ID {}", cards.size(), userId);
        return cards;
    }

    public CardDto updateBalance(String number, BigDecimal amountToAdd) {
        log.info("Обновление баланса карты {} на сумму {}", CardMaskUtil.maskNumber(number), amountToAdd);

        Card card = cardRepository.findByNumberHash(EncryptionUtil.encrypt(number))
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена при обновлении баланса", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        card.setBalance(card.getBalance().add(amountToAdd));
        Card saved = cardRepository.save(card);
        saved.setNumber(EncryptionUtil.decrypt(saved.getNumber()));

        log.info("Баланс карты {} успешно обновлен. Новый баланс: {}", CardMaskUtil.maskNumber(number), saved.getBalance());
        return toDto(saved);
    }

    @Transactional
    public void transfer(String username, CardTransferRequest request) {
        log.info("Пользователь {} инициирует перевод {} с {} на {}", username,
                request.amount(), CardMaskUtil.maskNumber(request.fromCard()), CardMaskUtil.maskNumber(request.toCard()));

        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Пользователь {} не найден при попытке перевода", username);
                    return new RuntimeException("User not found");
                });

        String fromHash = DigestUtils.sha256Hex(request.fromCard());
        String toHash = DigestUtils.sha256Hex(request.toCard());

        Card from = cardRepository.findByNumberHash(fromHash)
                .orElseThrow(() -> {
                    log.warn("Исходная карта {} не найдена", CardMaskUtil.maskNumber(request.fromCard()));
                    return new CardNotFoundException("Source card not found");
                });
        Card to = cardRepository.findByNumberHash(toHash)
                .orElseThrow(() -> {
                    log.warn("Целевая карта {} не найдена", CardMaskUtil.maskNumber(request.toCard()));
                    return new CardNotFoundException("Target card not found");
                });

        if (!from.getUser().getId().equals(currentUser.getId()) || !to.getUser().getId().equals(currentUser.getId())) {
            log.error("Попытка перевода между чужими картами пользователем {}", username);
            throw new DifferentUserTransferException("Нельзя переводить чужие карты");
        }

        if (from.getBalance().compareTo(request.amount()) < 0) {
            log.error("Недостаточно средств на карте {} для перевода {} пользователем {}",
                    CardMaskUtil.maskNumber(request.fromCard()), request.amount(), username);
            throw new InsufficientFundsException("Недостаточно средств для перевода");
        }

        from.setBalance(from.getBalance().subtract(request.amount()));
        to.setBalance(to.getBalance().add(request.amount()));

        cardRepository.save(from);
        cardRepository.save(to);

        log.info("Перевод {} с {} на {} выполнен успешно", request.amount(),
                CardMaskUtil.maskNumber(request.fromCard()), CardMaskUtil.maskNumber(request.toCard()));
    }

    private CardDto toDto(Card card) {
        return new CardDto(
                CardMaskUtil.maskNumber(card.getNumber()),
                card.getOwner(),
                card.getBalance(),
                card.getStatus().name()
        );
    }

    public CardDto saveCard(Card card) {
        log.info("Сохранение новой карты для пользователя {}", card.getOwner());

        String originalNumber = card.getNumber();
        card.setNumber(EncryptionUtil.encrypt(originalNumber));
        card.setNumberHash(DigestUtils.sha256Hex(originalNumber));

        Card saved = cardRepository.save(card);
        log.info("Карта {} успешно сохранена", CardMaskUtil.maskNumber(originalNumber));
        return toDto(saved);
    }

    @Transactional
    public void deleteCard(String number) {
        log.info("Удаление карты {}", CardMaskUtil.maskNumber(number));

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена при удалении", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        cardRepository.delete(card);
        log.info("Карта {} успешно удалена", CardMaskUtil.maskNumber(number));
    }

    public void blockCard(String number) {
        log.info("Блокировка карты {}", CardMaskUtil.maskNumber(number));

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена при блокировке", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        if (card.getStatus() == CardStatus.BLOCKED) {
            log.warn("Карта {} уже заблокирована", CardMaskUtil.maskNumber(number));
            throw new IllegalStateException("Карта уже заблокирована");
        }

        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
        log.info("Карта {} успешно заблокирована", CardMaskUtil.maskNumber(number));
    }

    public void activateCard(String number) {
        log.info("Активация карты {}", CardMaskUtil.maskNumber(number));

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> {
                    log.warn("Карта {} не найдена при активации", CardMaskUtil.maskNumber(number));
                    return new CardNotFoundException("Card not found");
                });

        if (card.getStatus() == CardStatus.ACTIVE) {
            log.warn("Карта {} уже активна", CardMaskUtil.maskNumber(number));
            throw new IllegalStateException("Карта уже активна");
        }

        card.setStatus(CardStatus.ACTIVE);
        cardRepository.save(card);
        log.info("Карта {} успешно активирована", CardMaskUtil.maskNumber(number));
    }
}