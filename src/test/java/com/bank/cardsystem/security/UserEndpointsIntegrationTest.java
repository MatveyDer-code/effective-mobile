package com.bank.cardsystem.security;

import com.bank.cardsystem.dto.UserDto;
import com.bank.cardsystem.entity.Role;
import com.bank.cardsystem.entity.User;
import com.bank.cardsystem.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class UserEndpointsIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("cardsdb")
            .withUsername("test")
            .withPassword("test");

    @LocalServerPort
    private int port;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;
    private String userToken;
    private User admin;
    private User user;

    @BeforeEach
    void setUp() throws Exception {
        userRepository.deleteAll();

        admin = userRepository.save(new User(null, "admin", "password", Role.ADMIN, null));
        user = userRepository.save(new User(null, "bob", "password", Role.USER, null));

        adminToken = TestUtils.obtainAccessToken(mockMvc, "admin", "password");
        userToken = TestUtils.obtainAccessToken(mockMvc, "bob", "password");
    }

    @Test
    void shouldAllowAdminToGetAllUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username == 'admin')]").exists())
                .andExpect(jsonPath("$[?(@.username == 'bob')]").exists());
    }

    @Test
    void shouldForbidUserToGetAllUsers() throws Exception {
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToCreateUpdateDeleteUser() throws Exception {
        UserDto newUser = new UserDto(null, "alice", "password");
        String json = objectMapper.writeValueAsString(newUser);

        String response = mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        UserDto created = objectMapper.readValue(response, UserDto.class);

        UserDto updatedUser = new UserDto(created.id(), "alice_updated", "password");
        mockMvc.perform(put("/api/users/" + created.id())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedUser)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/users/" + created.id())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void shouldForbidUserToCreateUpdateDeleteUser() throws Exception {
        UserDto newUser = new UserDto(null, "alice", "password");
        String json = objectMapper.writeValueAsString(newUser);

        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }
}