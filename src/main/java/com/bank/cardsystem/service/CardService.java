package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.repository.CardRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;

    public List<CardDto> getCardsByUserId(Long userId) {
        User user = new User();
        user.setId(userId);
        return cardRepository.findByUser(user).stream()
                .map(this::toDto)
                .toList();
    }

    public CardDto getCardByNumberDto(String number) {
        Card card = cardRepository.findByNumber(number)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));
        return toDto(card);
    }

    public CardDto updateBalance(String number, BigDecimal amountToAdd) {
        Card card = cardRepository.findByNumber(number)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));
        card.setBalance(card.getBalance().add(amountToAdd));
        Card saved = cardRepository.save(card);
        return toDto(saved);
    }

    @Transactional
    public void transfer(String fromCardNumber, String toCardNumber, BigDecimal amount) {
        Card from = cardRepository.findByNumber(fromCardNumber)
                .orElseThrow(() -> new CardNotFoundException("Source card not found"));
        Card to = cardRepository.findByNumber(toCardNumber)
                .orElseThrow(() -> new CardNotFoundException("Target card not found"));

        if (!from.getUser().getId().equals(to.getUser().getId())) {
            throw new IllegalArgumentException("Перевод возможен только между картами одного пользователя");
        }

        if (from.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Недостаточно средств для перевода");
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        cardRepository.save(from);
        cardRepository.save(to);
    }

    private CardDto toDto(Card card) {
        return new CardDto(
                maskNumber(card.getNumber()),
                card.getOwner(),
                card.getBalance(),
                card.getStatus().name()
        );
    }

    private String maskNumber(String number) {
        return "**** **** **** " + number.substring(number.length() - 4);
    }
}