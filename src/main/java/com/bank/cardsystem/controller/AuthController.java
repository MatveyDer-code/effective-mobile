package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.AuthRequest;
import com.bank.cardsystem.security.JwtUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {
        log.info("Попытка входа пользователя {}", request.username());
        String token = jwtUtil.generateToken(request.username());
        log.info("Пользователь {} успешно аутентифицирован, выдан токен", request.username());
        return ResponseEntity.ok(Map.of("token", token));
    }
}