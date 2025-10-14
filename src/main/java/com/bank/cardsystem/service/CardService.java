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
public class CardService {

    private final CardRepository cardRepository;

    private final UserRepository userRepository;

    public void requestFreeze(String username, String number) {
        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        if (!card.getUser().getId().equals(currentUser.getId())) {
            throw new SecurityException("Нельзя заморозить чужую карту");
        }

        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new IllegalStateException("Можно заморозить только активную карту");
        }

        card.setStatus(CardStatus.FREEZED);
        cardRepository.save(card);
    }

    public Page<CardDto> getCardsForCurrentUser(String search, int page, int size) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        Pageable pageable = PageRequest.of(page, size);

        Page<Card> cardsPage = cardRepository.findByUserAndNumberContaining(currentUser, search, pageable);

        return cardsPage.map(card -> {
            card.setNumber(EncryptionUtil.decrypt(card.getNumber()));
            return toDto(card);
        });
    }

    public List<CardDto> getAllCardsForAdmin() {
        return cardRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    public List<CardDto> getCardsByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return cardRepository.findByUser(user).stream()
                .map(this::toDto)
                .toList();
    }

    public CardDto getCardByNumberForUser(String number, String username) {
        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        card.setNumber(EncryptionUtil.decrypt(card.getNumber()));
        CardDto dto = toDto(card);

        if (!dto.owner().equals(username)) {
            throw new SecurityException("Доступ к чужой карте запрещён");
        }

        return dto;
    }

    public List<CardDto> getCardsByUserId(Long userId) {
        User user = new User();
        user.setId(userId);
        return cardRepository.findByUser(user).stream()
                .map(this::toDto)
                .toList();
    }

    public CardDto updateBalance(String number, BigDecimal amountToAdd) {
        Card card = cardRepository.findByNumberHash(EncryptionUtil.encrypt(number))
                .orElseThrow(() -> new CardNotFoundException("Card not found"));
        card.setBalance(card.getBalance().add(amountToAdd));
        Card saved = cardRepository.save(card);
        saved.setNumber(EncryptionUtil.decrypt(saved.getNumber()));
        return toDto(saved);
    }

    @Transactional
    public void transfer(String username, CardTransferRequest request) {
        User currentUser = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String fromHash = DigestUtils.sha256Hex(request.fromCard());
        String toHash = DigestUtils.sha256Hex(request.toCard());

        Card from = cardRepository.findByNumberHash(fromHash)
                .orElseThrow(() -> new CardNotFoundException("Source card not found"));
        Card to = cardRepository.findByNumberHash(toHash)
                .orElseThrow(() -> new CardNotFoundException("Target card not found"));

        if (!from.getUser().getId().equals(currentUser.getId()) ||
                !to.getUser().getId().equals(currentUser.getId())) {
            throw new DifferentUserTransferException("Нельзя переводить чужие карты");
        }

        if (from.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException("Недостаточно средств для перевода");
        }

        from.setBalance(from.getBalance().subtract(request.amount()));
        to.setBalance(to.getBalance().add(request.amount()));

        cardRepository.save(from);
        cardRepository.save(to);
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
        String originalNumber = card.getNumber();

        card.setNumber(EncryptionUtil.encrypt(originalNumber));
        card.setNumberHash(DigestUtils.sha256Hex(originalNumber));

        Card saved = cardRepository.save(card);
        return toDto(saved);
    }

    @Transactional
    public void deleteCard(String number) {
        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));
        cardRepository.delete(card);
    }

    public void blockCard(String number) {
        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        if (card.getStatus() == CardStatus.BLOCKED) {
            throw new IllegalStateException("Карта уже заблокирована");
        }

        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
    }

    public void activateCard(String number) {
        String hash = DigestUtils.sha256Hex(number);
        Card card = cardRepository.findByNumberHash(hash)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));

        if (card.getStatus() == CardStatus.ACTIVE) {
            throw new IllegalStateException("Карта уже активна");
        }

        card.setStatus(CardStatus.ACTIVE);
        cardRepository.save(card);
    }
}