
package com.example.webhook.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import com.example.webhook.dto.auth.RegisterRequest;
import com.example.webhook.exception.UserAlreadyExistsException;
import com.example.webhook.repository.UserRepository;

@SpringBootTest
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @MockitoSpyBean
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
            "peter",
            "peter@example.com",
            "PeterPassword123"
        );

        var userId = authService.register(request);

        var user = userRepository.findByUsername("peter")
            .orElseThrow();

        assertEquals(userId, user.id());
        assertEquals("peter@example.com", user.email());
        assertTrue(user.enabled());

        assertNotEquals(request.password(), user.passwordHash());

        assertTrue(
            passwordEncoder.matches(
                request.password(),
                user.passwordHash()
            )
        );

        var roles = userRepository.findRolesByUserId(user.id());

        assertEquals(1, roles.size());
        assertEquals("ROLE_USER", roles.get(0).name());
    }

    @Test
    void shouldRejectDuplicateUsername() {

        authService.register(
            new RegisterRequest(
                "peter",
                "peter@example.com",
                "PeterPassword123"
            )
        );

        assertThrows(
            UserAlreadyExistsException.class,
            () -> authService.register(
                new RegisterRequest(
                    "peter",
                    "another@example.com",
                    "AnotherPassword123"
                )
            )
        );
    }

    @Test
    void shouldRejectDuplicateEmail() {

        authService.register(
            new RegisterRequest(
                "peter",
                "peter@example.com",
                "PeterPassword123"
            )
        );

        assertThrows(
            UserAlreadyExistsException.class,
            () -> authService.register(
                new RegisterRequest(
                    "john",
                    "peter@example.com",
                    "JohnPassword123"
                )
            )
        );
    }

    @Test
    void shouldNotStorePlainTextPassword() {

        authService.register(
            new RegisterRequest(
                "mary",
                "mary@example.com",
                "MaryPassword123"
            )
        );

        var user = userRepository.findByUsername("mary")
            .orElseThrow();

        assertFalse(
            user.passwordHash().equals("MaryPassword123")
        );
    }

    @Test
    void shouldHandleDatabaseDuplicateWhenExistenceCheckMissesIt() {

        authService.register(
            new RegisterRequest(
                "peter",
                "peter@example.com",
                "PeterPassword123"
            )
        );

        // Simulate a race condition:
        // The existence check incorrectly reports that the username is available.
        doReturn(false)
            .when(userRepository)
            .existsByUsername("peter");

        assertThrows(
            UserAlreadyExistsException.class,
            () -> authService.register(
                new RegisterRequest(
                    "peter",
                    "another@example.com",
                    "AnotherPassword123"
                )
            )
        );
    }
}
