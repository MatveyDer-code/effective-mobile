package com.bank.cardsystem.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleValidationExceptions_shouldReturnBadRequestWithFieldErrors() {BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "userDto");
        bindingResult.addError(new FieldError("userDto", "username", "Username cannot be blank"));
        bindingResult.addError(new FieldError("userDto", "password", "Password must be at least 6 chars"));

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        // when
        ResponseEntity<Map<String, Object>> response = handler.handleValidationExceptions(ex);

        // then
        assertThat(response.getStatusCode().value()).isEqualTo(400);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(400);
        assertThat(body.get("message")).isEqualTo("Ошибка валидации");

        @SuppressWarnings("unchecked")
        Map<String, String> fieldErrors = (Map<String, String>) body.get("fieldErrors");

        assertThat(fieldErrors)
                .containsEntry("username", "Username cannot be blank")
                .containsEntry("password", "Password must be at least 6 chars");
    }

    @Test
    void handleCardNotFound_shouldReturnNotFound() {
        CardNotFoundException ex = new CardNotFoundException("Card not found");
        ResponseEntity<Map<String, Object>> response = handler.handleCardNotFound(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(404);
        assertThat(body.get("message")).isEqualTo("Card not found");
    }

    @Test
    void handleForbidden_shouldReturnForbidden() {
        DifferentUserTransferException ex = new DifferentUserTransferException("Access denied");
        ResponseEntity<Map<String, Object>> response = handler.handleForbidden(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(403);
        assertThat(body.get("message")).isEqualTo("Access denied");
    }

    @Test
    void handleInsufficientFunds_shouldReturnBadRequest() {
        InsufficientFundsException ex = new InsufficientFundsException("Недостаточно средств");
        ResponseEntity<Map<String, Object>> response = handler.handleInsufficientFunds(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(400);
        assertThat(body.get("message")).isEqualTo("Недостаточно средств");
    }

    @Test
    void handleAll_shouldReturnInternalServerError() {
        Exception ex = new Exception("Unexpected");
        ResponseEntity<Map<String, Object>> response = handler.handleAll(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(500);
        assertThat(body.get("message")).isEqualTo("Внутренняя ошибка сервера");
    }
}