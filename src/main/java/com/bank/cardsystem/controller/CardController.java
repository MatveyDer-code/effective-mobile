package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping
    public ResponseEntity<List<CardDto>> getCardsForCurrentUser(
            @AuthenticationPrincipal UserDetails currentUserDetails) {

        List<CardDto> cards = cardService.getCardsByUsername(currentUserDetails.getUsername());
        if (cards.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(cards);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{number}")
    public ResponseEntity<CardDto> getCardByNumberForCurrentUser(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @PathVariable String number) {

        CardDto card = cardService.getCardByNumberForUser(number, currentUserDetails.getUsername());
        return ResponseEntity.ok(card);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @RequestBody @Valid CardTransferRequest request) {

        cardService.transfer(currentUserDetails.getUsername(), request);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{number}")
    public ResponseEntity<Void> deleteCard(@PathVariable String number) {
        cardService.deleteCard(number);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{number}/block")
    public ResponseEntity<Void> blockCard(@PathVariable String number) {
        cardService.blockCard(number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{number}/activate")
    public ResponseEntity<Void> activateCard(@PathVariable String number) {
        cardService.activateCard(number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public ResponseEntity<List<CardDto>> getAllCardsForAdmin() {
        List<CardDto> cards = cardService.getAllCardsForAdmin();
        if (cards.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(cards);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/search")
    public ResponseEntity<Page<CardDto>> searchCardsForCurrentUser(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<CardDto> cards = cardService.getCardsForCurrentUser(query, page, size);
        if (cards.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(cards);
    }

    @PatchMapping("/{number}/freeze")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Void> requestFreezeCard(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @PathVariable String number) {

        cardService.requestFreeze(currentUserDetails.getUsername(), number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CardDto> createCard(@RequestBody @Valid Card card) {
        CardDto created = cardService.saveCard(card);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}