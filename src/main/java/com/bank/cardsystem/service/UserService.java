package com.bank.cardsystem.service;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.exception.UserNotFoundException;
import com.bank.cardsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.info("Загрузка пользователя по имени: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Пользователь {} не найден", username);
                    return new UsernameNotFoundException("User not found");
                });

        log.debug("Пользователь найден: {} с ролью {}", user.getUsername(), user.getRole());
        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );
    }

    public List<UserDto> getAllUsers() {
        log.info("Получение всех пользователей");
        List<UserDto> users = userRepository.findAll()
                .stream()
                .map(u -> new UserDto(u.getId(), u.getUsername(), u.getPassword()))
                .toList();
        log.debug("Найдено пользователей: {}", users.size());
        return users;
    }

    public UserDto createUser(UserDto userDto) {
        log.info("Создание нового пользователя: {}", userDto.username());
        User user = new User();
        user.setUsername(userDto.username());
        user.setPassword(passwordEncoder.encode(userDto.password()));
        user.setRole(Role.USER);
        userRepository.save(user);
        log.debug("Пользователь {} создан с ID {}", user.getUsername(), user.getId());
        return new UserDto(user.getId(), user.getUsername(), userDto.password());
    }

    public UserDto getUserById(Long id) {
        log.info("Получение пользователя по ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Пользователь с ID {} не найден", id);
                    return new UserNotFoundException("User not found");
                });
        log.debug("Пользователь найден: {}", user.getUsername());
        return new UserDto(user.getId(), user.getUsername(), user.getPassword());
    }

    public UserDto updateUser(Long id, UserDto userDto) {
        log.info("Обновление пользователя с ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Пользователь с ID {} не найден для обновления", id);
                    return new UserNotFoundException("User not found");
                });
        user.setUsername(userDto.username());
        if (userDto.password() != null && !userDto.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(userDto.password()));
            log.debug("Пароль пользователя обновлён");
        }
        userRepository.save(user);
        log.debug("Пользователь {} обновлён", user.getUsername());
        return new UserDto(user.getId(), user.getUsername(), user.getPassword());
    }

    public void deleteUser(Long id) {
        log.info("Удаление пользователя с ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Пользователь с ID {} не найден для удаления", id);
                    return new UserNotFoundException("User not found");
                });
        userRepository.delete(user);
        log.debug("Пользователь {} удалён", user.getUsername());
    }
}