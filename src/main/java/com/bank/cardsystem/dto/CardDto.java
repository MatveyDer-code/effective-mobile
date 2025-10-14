package com.bank.cardsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CardDto(
        @NotBlank(message = "Номер карты обязателен")
        String number,

        @NotBlank(message = "Владелец карты обязателен")
        String owner,

        @NotNull(message = "Баланс обязателен")
        @Positive(message = "Баланс должен быть больше 0")
        BigDecimal balance,

        @NotBlank(message = "Статус карты обязателен")
        String status
) {}