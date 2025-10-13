package com.bank.cardsystem.security;

import com.bank.cardsystem.dto.AuthRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TestUtils {

    public static String obtainAccessToken(MockMvc mockMvc, String username, String password) throws Exception {
        AuthRequest authRequest = new AuthRequest(username, password);
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(authRequest);

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Map<String, String> map = mapper.readValue(response, Map.class);
        return map.get("token"); // возвращаем только сам токен
    }
}