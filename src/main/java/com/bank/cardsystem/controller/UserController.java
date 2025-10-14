package com.bank.cardsystem.controller;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<UserDto> getAllUsers() {
        log.info("Админ запрашивает всех пользователей");
        List<UserDto> users = userService.getAllUsers();
        log.info("Админ получил {} пользователей", users.size());
        return users;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/by-username/{username}")
    public UserDetails getUserByUsername(@PathVariable String username) {
        log.info("Админ запрашивает пользователя по username='{}'", username);
        UserDetails userDetails = userService.loadUserByUsername(username);
        log.info("Админ получил пользователя '{}'", username);
        return userDetails;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public UserDto getUserById(@PathVariable Long id) {
        log.info("Админ запрашивает пользователя с id={}", id);
        UserDto user = userService.getUserById(id);
        log.info("Админ получил пользователя {} с id={}", user.username(), id);
        return user;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public UserDto createUser(@Valid @RequestBody UserDto userDto) {
        log.info("Админ создаёт пользователя '{}'", userDto.username());
        UserDto created = userService.createUser(userDto);
        log.info("Пользователь '{}' создан с id={}", created.username(), created.id());
        return created;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public UserDto updateUser(@PathVariable Long id, @Valid @RequestBody UserDto userDto) {
        log.info("Админ обновляет пользователя id={} с username='{}'", id, userDto.username());
        UserDto updated = userService.updateUser(id, userDto);
        log.info("Пользователь id={} обновлён с новым username='{}'", id, updated.username());
        return updated;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.info("Админ удаляет пользователя с id={}", id);
        userService.deleteUser(id);
        log.info("Пользователь с id={} удалён", id);
        return ResponseEntity.noContent().build();
    }
}