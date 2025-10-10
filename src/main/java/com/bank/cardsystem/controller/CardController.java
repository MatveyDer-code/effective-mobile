package com.bank.cardsystem.controller;

import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @GetMapping
    public List<Card> getCardsByUser(@RequestParam("userId") Long userId) {
        return cardService.getCardsByUserId(userId);
    }

    @GetMapping("/{number}")
    public Card getCardByNumber(@PathVariable String number) {
        return cardService.getCardByNumber(number);
    }
}
