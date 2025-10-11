package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.exception.DifferentUserTransferException;
import com.bank.cardsystem.exception.InsufficientFundsException;
import com.bank.cardsystem.repository.CardRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

import static com.bank.cardsystem.util.CardMaskUtil.maskNumber;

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
    public void transfer(CardTransferRequest request) {
        Card from = cardRepository.findByNumber(request.fromCard())
                .orElseThrow(() -> new CardNotFoundException("Source card not found"));
        Card to = cardRepository.findByNumber(request.toCard())
                .orElseThrow(() -> new CardNotFoundException("Target card not found"));

        if (!from.getUser().getId().equals(to.getUser().getId())) {
            throw new DifferentUserTransferException("Перевод возможен только между картами одного пользователя");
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
                maskNumber(card.getNumber()),
                card.getOwner(),
                card.getBalance(),
                card.getStatus().name()
        );
    }

}