
package com.example.webhook.service;

import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.webhook.dto.auth.LoginRequest;
import com.example.webhook.dto.auth.LoginResponse;
import com.example.webhook.dto.auth.RegisterRequest;
import com.example.webhook.exception.UserAlreadyExistsException;
import com.example.webhook.model.Role;
import com.example.webhook.model.User;
import com.example.webhook.repository.RoleRepository;
import com.example.webhook.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final long accessTokenMinutes;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        @Value("${jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    @Transactional
    public UUID register(RegisterRequest request) {

        // Check whether the username is already registered.
        if (userRepository.existsByUsername(request.username())) {
            throw new UserAlreadyExistsException(
                "Username is already taken"
            );
        }

        // Check whether the email is already registered.
        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(
                "Email is already registered"
            );
        }

        // Retrieve the default role assigned to new users.
        Role defaultRole = roleRepository.findByName("ROLE_USER")
            .orElseThrow(() ->
                new IllegalStateException("Default USER role not found")
            );

        // Hash the password before storing it.
        String passwordHash = passwordEncoder.encode(request.password());

        // Create the user.
        User user = new User(
            UUID.randomUUID(),
            request.username(),
            request.email(),
            passwordHash,
            true,
            Instant.now().getEpochSecond()
        );

        boolean userSaved;

        try {

            // Attempt to save the user in the database.
            userSaved = userRepository.save(user);

        } catch (DataIntegrityViolationException exception) {

            // Handle database uniqueness violations translated by Spring.
            throw new UserAlreadyExistsException(
                "Username or email is already registered"
            );

        } catch (UncategorizedSQLException exception) {

            // Handle SQLite-specific unique constraint violations.
            if (isUniqueConstraintViolation(exception)) {
                throw new UserAlreadyExistsException(
                    "Username or email is already registered"
                );
            }

            // Allow unrelated database errors to propagate.
            throw exception;
        }

        if (!userSaved) {
            throw new IllegalStateException(
                "Failed to save registered user"
            );
        }

        // Assign the default ROLE_USER role.
        boolean roleAssigned = userRepository.assignRole(
            user.id(),
            defaultRole.id()
        );

        if (!roleAssigned) {
            throw new IllegalStateException(
                "Failed to assign default USER role"
            );
        }

        return user.id();
    }

    public LoginResponse login(LoginRequest request) {

        // Authenticate the supplied username and password.
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                request.username(),
                request.password()
            )
        );

        // Generate a JWT access token after successful authentication.
        String accessToken = jwtService.generateAccessToken(authentication);

        return new LoginResponse(
            accessToken,
            "Bearer",
            accessTokenMinutes * 60
        );
    }

    /**
     * Checks whether an UncategorizedSQLException represents
     * a SQLite unique constraint violation.
     *
     * @param exception the database exception
     * @return true if a unique constraint violation was detected
     */
    private boolean isUniqueConstraintViolation(
        UncategorizedSQLException exception
    ) {

        SQLException sqlException = exception.getSQLException();

        while (sqlException != null) {

            String message = sqlException.getMessage();

            if (message != null &&
                (message.contains("SQLITE_CONSTRAINT_UNIQUE") ||
                 message.contains("UNIQUE constraint failed"))) {

                return true;
            }

            sqlException = sqlException.getNextException();
        }

        return false;
    }
}
