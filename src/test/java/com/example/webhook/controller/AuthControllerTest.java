
package com.example.webhook.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.webhook.dto.auth.RegisterRequest;
import com.example.webhook.exception.UserAlreadyExistsException;
import com.example.webhook.service.AuthService;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        UUID userId = UUID.randomUUID();

        org.mockito.Mockito.when(
            authService.register(
                org.mockito.ArgumentMatchers.any(RegisterRequest.class)
            )
        ).thenReturn(userId);

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "username": "peter",
                        "email": "peter@example.com",
                        "password": "PeterPassword123"
                    }
                    """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.message")
            .value("User registered successfully"))
        .andExpect(jsonPath("$.userId").value(userId.toString()));
    }

    @Test
    void shouldRejectInvalidRegistrationInput() throws Exception {

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "username": "",
                        "email": "invalid-email",
                        "password": "123"
                    }
                    """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectDuplicateUsername() throws Exception {

        org.mockito.Mockito.when(
            authService.register(
                org.mockito.ArgumentMatchers.any(RegisterRequest.class)
            )
        ).thenThrow(
            new UserAlreadyExistsException("Username is already taken")
        );

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "username": "peter",
                        "email": "another@example.com",
                        "password": "PeterPassword123"
                    }
                    """)
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message")
            .value("Username is already taken"));
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        org.mockito.Mockito.when(
            authService.register(
                org.mockito.ArgumentMatchers.any(RegisterRequest.class)
            )
        ).thenThrow(
            new UserAlreadyExistsException("Email is already registered")
        );

        mockMvc.perform(
            post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "username": "anotheruser",
                        "email": "peter@example.com",
                        "password": "PeterPassword123"
                    }
                    """)
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message")
            .value("Email is already registered"));
    }
}
