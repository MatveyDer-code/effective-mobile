package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private User user1;
    private User user2;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        user1 = new User();
        user1.setId(1L);
        user1.setUsername("alice");

        user2 = new User();
        user2.setId(2L);
        user2.setUsername("bob");
    }

    @Test
    void shouldReturnAllUsers() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(
            new UserDto(1L, "alice", "password"),
            new UserDto(2L, "bob", "password")
        ));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("alice"))
                .andExpect(jsonPath("$[1].username").value("bob"));
    }

    @Test
    void shouldReturnUserByUsername() throws Exception {
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("alice")
                .password("password")
                .roles("ADMIN")
                .build();

        when(userService.loadUserByUsername("alice")).thenReturn(userDetails);

        mockMvc.perform(get("/api/users/by-username/alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void shouldReturnUserById() throws Exception {
        UserDto user = new UserDto(1L, "alice", "password");
        when(userService.getUserById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
    }

    @Test
    void shouldCreateUser() throws Exception {
        UserDto newUser = new UserDto(null, "charlie", "secretPassword");
        UserDto createdUser = new UserDto(3L, "charlie", "secretPassword");
        when(userService.createUser(newUser)).thenReturn(createdUser);

        mockMvc.perform(post("/api/users")
                        .contentType("application/json")
                        .content("""
                    {"username":"charlie","password":"secretPassword"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.username").value("charlie"));
    }

    @Test
    void shouldUpdateUser() throws Exception {
        UserDto updateUser = new UserDto(null, "alice_updated", "newPass");
        UserDto updated = new UserDto(1L, "alice_updated", "newPass");
        when(userService.updateUser(1L, updateUser)).thenReturn(updated);

        mockMvc.perform(put("/api/users/1")
                        .contentType("application/json")
                        .content("""
                    {"username":"alice_updated","password":"newPass"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice_updated"));
    }

    @Test
    void shouldDeleteUser() throws Exception {
        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isNoContent());
    }
}