package com.bank.cardsystem.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        userDetails = User.builder()
                .username("bob")
                .password("password")
                .authorities(List.of())
                .build();
    }

    @Test
    void shouldGenerateAndExtractUsername() {
        String token = jwtUtil.generateToken(userDetails.getUsername());
        String username = jwtUtil.extractUsername(token);

        assertEquals("bob", username);
    }

    @Test
    void shouldValidateTokenSuccessfully() {
        String token = jwtUtil.generateToken(userDetails.getUsername());
        assertTrue(jwtUtil.validateToken(token, userDetails));
    }

    @Test
    void shouldFailValidationForIncorrectUser() {
        String token = jwtUtil.generateToken(userDetails.getUsername());
        UserDetails otherUser = User.builder()
                .username("alice")
                .password("password")
                .authorities(List.of())
                .build();

        assertFalse(jwtUtil.validateToken(token, otherUser));
    }

    @Test
    void shouldThrowExceptionForMalformedToken() {
        assertThrows(Exception.class, () -> jwtUtil.extractUsername("invalid.token.here"));
    }
}