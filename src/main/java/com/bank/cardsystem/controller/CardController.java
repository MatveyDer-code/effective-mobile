package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.CardDto;
import com.bank.cardsystem.dto.CardTransferRequest;
import com.bank.cardsystem.entity.Card;
import com.bank.cardsystem.service.CardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class CardController {

    private final CardService cardService;

    @PreAuthorize("hasRole('USER')")
    @GetMapping
    public ResponseEntity<List<CardDto>> getCardsForCurrentUser(
            @AuthenticationPrincipal UserDetails currentUserDetails) {

        log.info("Пользователь {} запрашивает свои карты", currentUserDetails.getUsername());
        List<CardDto> cards = cardService.getCardsByUsername(currentUserDetails.getUsername());
        if (cards.isEmpty()) {
            log.info("У пользователя {} нет карт", currentUserDetails.getUsername());
            return ResponseEntity.noContent().build();
        }
        log.info("Пользователь {} получил {} карт", currentUserDetails.getUsername(), cards.size());
        return ResponseEntity.ok(cards);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{number}")
    public ResponseEntity<CardDto> getCardByNumberForCurrentUser(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @PathVariable String number) {

        log.info("Пользователь {} запрашивает карту {}", currentUserDetails.getUsername(), number);
        CardDto card = cardService.getCardByNumberForUser(number, currentUserDetails.getUsername());
        log.info("Пользователь {} получил данные по карте {}", currentUserDetails.getUsername(), number);
        return ResponseEntity.ok(card);
    }

    @PreAuthorize("hasRole('USER')")
    @PostMapping("/transfer")
    public ResponseEntity<Void> transfer(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @RequestBody @Valid CardTransferRequest request) {

        log.info("Пользователь {} инициировал перевод с {} на {} суммы {}",
                currentUserDetails.getUsername(), request.fromCard(), request.toCard(), request.amount());
        cardService.transfer(currentUserDetails.getUsername(), request);
        log.info("Пользователь {} успешно перевел средства", currentUserDetails.getUsername());
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{number}")
    public ResponseEntity<Void> deleteCard(@PathVariable String number) {
        log.info("Админ удаляет карту {}", number);
        cardService.deleteCard(number);
        log.info("Карта {} удалена", number);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{number}/block")
    public ResponseEntity<Void> blockCard(@PathVariable String number) {
        log.info("Админ блокирует карту {}", number);
        cardService.blockCard(number);
        log.info("Карта {} заблокирована", number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{number}/activate")
    public ResponseEntity<Void> activateCard(@PathVariable String number) {
        log.info("Админ активирует карту {}", number);
        cardService.activateCard(number);
        log.info("Карта {} активирована", number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public ResponseEntity<List<CardDto>> getAllCardsForAdmin() {
        log.info("Админ запрашивает все карты");
        List<CardDto> cards = cardService.getAllCardsForAdmin();
        if (cards.isEmpty()) {
            log.info("Карты отсутствуют");
            return ResponseEntity.noContent().build();
        }
        log.info("Админ получил {} карт", cards.size());
        return ResponseEntity.ok(cards);
    }

    @PreAuthorize("hasRole('USER')")
    @GetMapping("/search")
    public ResponseEntity<Page<CardDto>> searchCardsForCurrentUser(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("Пользователь выполняет поиск карт с query='{}', page={}, size={}", query, page, size);
        Page<CardDto> cards = cardService.getCardsForCurrentUser(query, page, size);
        if (cards.isEmpty()) {
            log.info("Поиск не вернул результатов");
            return ResponseEntity.noContent().build();
        }
        log.info("Поиск вернул {} карт", cards.getTotalElements());
        return ResponseEntity.ok(cards);
    }

    @PatchMapping("/{number}/freeze")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Void> requestFreezeCard(
            @AuthenticationPrincipal UserDetails currentUserDetails,
            @PathVariable String number) {

        log.info("Пользователь {} запрашивает заморозку карты {}", currentUserDetails.getUsername(), number);
        cardService.requestFreeze(currentUserDetails.getUsername(), number);
        log.info("Карта {} заморожена", number);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<CardDto> createCard(@RequestBody @Valid Card card) {
        log.info("Админ создаёт карту {}", card.getNumber());
        CardDto created = cardService.saveCard(card);
        log.info("Карта {} создана", card.getNumber());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}