package com.bank.cardsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CardTransferRequest(
        @NotBlank(message = "Номер карты отправителя обязателен")
        String fromCard,

        @NotBlank(message = "Номер карты получателя обязателен")
        String toCard,

        @NotNull(message = "Сумма перевода обязана быть указана")
        @Positive(message = "Сумма перевода должна быть больше 0")
        BigDecimal amount
) {}
