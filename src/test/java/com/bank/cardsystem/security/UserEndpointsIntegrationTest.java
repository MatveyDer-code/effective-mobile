package com.bank.cardsystem.security;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.dto.AuthRequest;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserEndpointsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String userToken;

    /**
     * Создаёт пользователей admin и user в БД перед каждым тестом, и получает их JWT через /api/auth/login.
     */
    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();

        User admin = new User();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("adminPass"));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        User user = new User();
        user.setUsername("user");
        user.setPassword(passwordEncoder.encode("userPass"));
        user.setRole(Role.USER);
        userRepository.save(user);

        AuthRequest adminLogin = new AuthRequest("admin", "adminPass");
        String adminLoginJson = objectMapper.writeValueAsString(adminLogin);
        MvcResult adminResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginJson))
                .andExpect(status().isOk())
                .andReturn();
        String adminResponse = adminResult.getResponse().getContentAsString();
        adminToken = objectMapper.readTree(adminResponse).get("token").asText();
        assertThat(adminToken).isNotBlank();

        AuthRequest userLogin = new AuthRequest("user", "userPass");
        String userLoginJson = objectMapper.writeValueAsString(userLogin);
        MvcResult userResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userLoginJson))
                .andExpect(status().isOk())
                .andReturn();
        String userResponse = userResult.getResponse().getContentAsString();
        userToken = objectMapper.readTree(userResponse).get("token").asText();
        assertThat(userToken).isNotBlank();
    }

    @Test
    void shouldAllowAdminToGetAllUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidUserToGetAllUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToCreateUpdateDeleteUser() throws Exception {
        // Создать пользователя
        UserDto newUser = new UserDto(null, "charlie", "pass123");
        String json = objectMapper.writeValueAsString(newUser);
        String response = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UserDto created = objectMapper.readValue(response, UserDto.class);
        Long userId = created.id();
        assertThat(userId).isNotNull();
        // Обновить пользователя
        UserDto updated = new UserDto(userId, "charlieUpdated", "newPass");
        mockMvc.perform(put("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("charlieUpdated"));
        // Удалить пользователя
        mockMvc.perform(delete("/api/users/{id}", userId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidUserToCreateUpdateDeleteUser() throws Exception {
        // Попытка создать пользователя
        UserDto newUser = new UserDto(null, "blockedUser", "pass123");
        String json = objectMapper.writeValueAsString(newUser);
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Сначала создаём пользователя как админ, чтобы попытаться обновить/удалить как обычный пользователь
        String createdResp = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UserDto created = objectMapper.readValue(createdResp, UserDto.class);
        Long userId = created.id();

        // Попытка обновить пользователя
        UserDto updated = new UserDto(userId, "blockedUserUpdated", "newPass");
        mockMvc.perform(put("/api/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updated))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Попытка удалить пользователя
        mockMvc.perform(delete("/api/users/{id}", userId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }
}