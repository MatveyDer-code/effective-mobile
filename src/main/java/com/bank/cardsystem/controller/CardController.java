package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.entity.Card;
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
    public List<CardDto> getCardsByUser(@RequestParam("userId") Long userId) {
        return cardService.getCardsByUserId(userId);
    }

    @GetMapping("/{number}")
    public CardDto getCardByNumber(@PathVariable String number) {
        return cardService.getCardByNumberDto(number);
    }
}
