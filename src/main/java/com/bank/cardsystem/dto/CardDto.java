package com.bank.cardsystem.dto;

import java.math.BigDecimal;

public record CardDto(
        String number,
        String owner,
        BigDecimal balance,
        String status
) {}