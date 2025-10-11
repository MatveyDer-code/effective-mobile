package com.bank.cardsystem.dto;

import java.math.BigDecimal;

public record CardTransferRequest(
        String fromCard,
        String toCard,
        BigDecimal amount
) {}
