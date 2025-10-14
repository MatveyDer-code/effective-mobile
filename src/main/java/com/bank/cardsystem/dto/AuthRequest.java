package com.bank.cardsystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequest (
    @NotBlank(message = "Имя пользователя обязательно")
    @Size(min = 3, message = "Имя пользователя должно содержать минимум 3 символа")
    String username,

    @NotBlank(message = "Пароль обязателен")
    @Size(min = 6, message = "Пароль должен содержать минимум 6 символов")
    String password
) {}