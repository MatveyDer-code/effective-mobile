package com.bank.cardsystem.dto;

public record UserDto(
        Long id,
        String username,
        String password
) {}
