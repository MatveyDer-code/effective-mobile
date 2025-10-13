package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.exception.CardNotFoundException;
import com.bank.cardsystem.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping
    public ResponseEntity<List<CardDto>> getCardsByUser(@RequestParam Long userId) {
        List<CardDto> cards = cardService.getCardsByUserId(userId);
        if (cards.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(cards);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{number}")
    public ResponseEntity<CardDto> getCardByNumber(@PathVariable String number) {
        try {
            CardDto card = cardService.getCardByNumberDto(number);
            return ResponseEntity.ok(card);
        } catch (CardNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(@RequestBody CardTransferRequest request) {
        try {
            cardService.transfer(request);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (CardNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{number}")
    public ResponseEntity<Void> deleteCard(@PathVariable String number) {
        try {
            cardService.deleteCard(number);
            return ResponseEntity.noContent().build();
        } catch (CardNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{number}/block")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> blockCard(@PathVariable String number) {
        try {
            cardService.blockCard(number);
            return ResponseEntity.ok().build();
        } catch (CardNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/{number}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> activateCard(@PathVariable String number) {
        try {
            cardService.activateCard(number);
            return ResponseEntity.ok().build();
        } catch (CardNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}