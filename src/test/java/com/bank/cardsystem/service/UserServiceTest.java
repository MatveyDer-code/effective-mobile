package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private UserRepository userRepository;
    private UserService userService;
    private PasswordEncoder passwordEncoder;


    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        userService = new UserService(userRepository, passwordEncoder);
    }


    @Test
    void shouldReturnUserByUsername() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setPassword("password123");
        user.setRole(Role.USER);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        UserDetails result = userService.loadUserByUsername("alice");

        assertNotNull(result);
        assertEquals("alice", result.getUsername());
        assertNotNull(result.getPassword());
        assertFalse(result.getPassword().isEmpty());
        assertNotNull(result.getAuthorities());
        assertFalse(result.getAuthorities().isEmpty());
    }


    @Test
    void shouldThrowWhenUserNotFound() {
        when(userRepository.findByUsername("bob")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername("bob"));
    }

    @Test
    void shouldReturnAllUsers() {
        User u1 = new User();
        u1.setId(1L);
        u1.setUsername("alice");
        u1.setPassword("password123");
        User u2 = new User();
        u2.setId(2L);
        u2.setUsername("bob");
        u2.setPassword("password123");

        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        List<UserDto> users = userService.getAllUsers();

        assertEquals(2, users.size());
        verify(userRepository).findAll();
    }

    @Test
    void shouldCreateUser() {
        UserDto dto = new UserDto(null, "charlie", "secretPassword");

        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(3L);
            return u;
        });

        UserDto result = userService.createUser(dto);

        assertNotNull(result);
        assertEquals(3L, result.id());
        assertEquals("charlie", result.username());
        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("secretPassword");
    }

    @Test
    void shouldReturnUserById() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserDto dto = userService.getUserById(1L);

        assertNotNull(dto);
        assertEquals(1L, dto.id());
        assertEquals("alice", dto.username());
    }

    @Test
    void shouldThrowWhenGetUserByIdNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> userService.getUserById(99L));
    }

    @Test
    void shouldUpdateUser() {
        User existing = new User();
        existing.setId(1L);
        existing.setUsername("alice");

        UserDto updateDto = new UserDto(null, "aliceUpdated", "newPassword");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDto updated = userService.updateUser(1L, updateDto);

        assertEquals("aliceUpdated", updated.username());
    }

    @Test
    void shouldDeleteUser() {
        User user = new User();
        user.setId(2L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        doNothing().when(userRepository).delete(user);

        userService.deleteUser(2L);

        verify(userRepository).delete(user);
    }
}