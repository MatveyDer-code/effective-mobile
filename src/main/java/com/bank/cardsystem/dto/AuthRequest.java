package com.bank.cardsystem.dto;

public record AuthRequest (
    String username,
    String password
) {}