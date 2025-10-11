package com.bank.cardsystem.service;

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

    @Transactional
    public void transfer(String fromCardNumber, String toCardNumber, BigDecimal amount) {
        Card from = getCardByNumber(fromCardNumber);
        Card to = getCardByNumber(toCardNumber);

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
}
