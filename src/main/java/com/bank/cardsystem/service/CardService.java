package com.bank.cardsystem.service;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.repository.CardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CardService {
    private final CardRepository cardRepository;

    public List<Card> getCardsByUserId(Long userId) {
        User user = new User();
        user.setId(userId);
        return cardRepository.findByUser(user);
    }

    public Card getCardByNumber(String number) {
        return cardRepository.findByNumber(number)
                .orElseThrow(() -> new CardNotFoundException("Card not found"));
    }

    public Card updateBalance(String number, BigDecimal amountToAdd) {
        Card card = getCardByNumber(number);
        card.setBalance(card.getBalance().add(amountToAdd));
        return cardRepository.save(card);
    }
}
