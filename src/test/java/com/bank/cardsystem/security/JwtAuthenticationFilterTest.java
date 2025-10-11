package com.bank.cardsystem.security;

import com.bank.cardsystem.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.context.SecurityContextHolder;

import jakarta.servlet.FilterChain;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private UserService userService;
    private JwtUtil jwtUtil;
    private JwtAuthenticationFilter filter;

    private UserDetails userDetails;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        jwtUtil = new JwtUtil();
        filter = new JwtAuthenticationFilter(userService);

        userDetails = User.withUsername("bob")
                .password("password")
                .authorities(List.of())
                .build();

        filterChain = mock(FilterChain.class);

        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldSetAuthenticationForValidToken() throws Exception {
        String token = jwtUtil.generateToken(userDetails.getUsername());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(userService.loadUserByUsername("bob")).thenReturn(userDetails);

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth, "Authentication должен быть установлен");
        assertEquals("bob", auth.getName());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotSetAuthenticationIfNoToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth, "Authentication не должен быть установлен без токена");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotSetAuthenticationForInvalidToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid.token.here");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNull(auth, "Authentication не должен быть установлен для некорректного токена");
        verify(filterChain).doFilter(request, response);
    }
}