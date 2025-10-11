package com.bank.cardsystem.service;

import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository userRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userService = new UserService(userRepository);
    }


    @Test
    void shouldReturnUserByUsername() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(Role.USER);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        UserDetails result = userService.loadUserByUsername("alice");

        assertNotNull(result);
        assertEquals("alice", result.getUsername());
    }


    @Test
    void shouldThrowWhenUserNotFound() {
        when(userRepository.findByUsername("bob")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername("bob"));
    }

    @Test
    void shouldReturnAllUsers() {
        User u1 = new User(); u1.setId(1L); u1.setUsername("alice");
        User u2 = new User(); u2.setId(2L); u2.setUsername("bob");

        when(userRepository.findAllWithCards()).thenReturn(List.of(u1, u2));

        List<User> users = userService.getAllUsers();

        assertEquals(2, users.size());
        verify(userRepository).findAllWithCards();
    }
}