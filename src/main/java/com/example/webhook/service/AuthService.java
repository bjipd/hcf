
package com.example.webhook.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UUID register(RegisterRequest request) {

        if (userRepository.existsByUsername(request.username())) {
            throw new UserAlreadyExistsException(
                "Username is already taken"
            );
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException(
                "Email is already registered"
            );
        }

        Role defaultRole = roleRepository.findByName("ROLE_USER")
            .orElseThrow(() ->
                new IllegalStateException("Default USER role not found")
            );

        String passwordHash = passwordEncoder.encode(request.password());

        User user = new User(
            UUID.randomUUID(),
            request.username(),
            request.email(),
            passwordHash,
            true,
            Instant.now().getEpochSecond()
        );

        userRepository.save(user);

        userRepository.assignRole(user.id(), defaultRole.id());

        return user.id();
    }
}
