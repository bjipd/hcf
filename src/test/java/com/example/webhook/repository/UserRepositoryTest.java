
package com.example.webhook.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.example.webhook.model.User;
import com.example.webhook.model.Role;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
private RoleRepository roleRepository;


    @Test
void shouldAssignRoleToUser() {

    User user = new User(
        UUID.randomUUID(),
        "peter",
        "peter@example.com",
        "$2a$12$exampleHashedPassword",
        true,
        Instant.now().getEpochSecond()
    );

    userRepository.save(user);

    Role adminRole = roleRepository.findByName("ROLE_ADMIN")
        .orElseThrow();

    boolean assigned = userRepository.assignRole(
        user.id(),
        adminRole.id()
    );

    assertTrue(assigned);
}


@Test
void shouldFindAllRolesAssignedToUser() {

    User user = new User(
        UUID.randomUUID(),
        "john",
        "john@example.com",
        "$2a$12$exampleHashedPassword",
        true,
        Instant.now().getEpochSecond()
    );

    userRepository.save(user);

    Role adminRole = roleRepository.findByName("ROLE_ADMIN")
        .orElseThrow();

    Role userRole = roleRepository.findByName("ROLE_USER")
        .orElseThrow();

    userRepository.assignRole(user.id(), adminRole.id());
    userRepository.assignRole(user.id(), userRole.id());

    var assignedRoles = userRepository.findRolesByUserId(user.id());

    assertEquals(2, assignedRoles.size());
    assertEquals("ROLE_ADMIN", assignedRoles.get(0).name());
    assertEquals("ROLE_USER", assignedRoles.get(1).name());
}


@Test
void shouldIgnoreDuplicateRoleAssignment() {

    User user = new User(
        UUID.randomUUID(),
        "mary",
        "mary@example.com",
        "$2a$12$exampleHashedPassword",
        true,
        Instant.now().getEpochSecond()
    );

    userRepository.save(user);

    Role adminRole = roleRepository.findByName("ROLE_ADMIN")
        .orElseThrow();

    boolean firstAssignment = userRepository.assignRole(
        user.id(),
        adminRole.id()
    );

    boolean secondAssignment = userRepository.assignRole(
        user.id(),
        adminRole.id()
    );

    assertTrue(firstAssignment);
    assertFalse(secondAssignment);

    var assignedRoles = userRepository.findRolesByUserId(user.id());

    assertEquals(1, assignedRoles.size());
}

    @Test
    void shouldSaveAndFindUser() {

        User user = new User(
            UUID.randomUUID(),
            "peter",
            "peter@example.com",
            "$2a$12$exampleHashedPassword",
            true,
            Instant.now().getEpochSecond()
        );

        boolean saved = userRepository.save(user);

        assertTrue(saved);

        var foundUser = userRepository.findByUsername("peter");

        assertTrue(foundUser.isPresent());
        assertEquals(user.id(), foundUser.get().id());
        assertEquals(user.username(), foundUser.get().username());
        assertEquals(user.email(), foundUser.get().email());
    }

    @Test
    void shouldFindUserByEmail() {

        User user = new User(
            UUID.randomUUID(),
            "john",
            "john@example.com",
            "$2a$12$exampleHashedPassword",
            true,
            Instant.now().getEpochSecond()
        );

        userRepository.save(user);

        var foundUser = userRepository.findByEmail("john@example.com");

        assertTrue(foundUser.isPresent());
        assertEquals("john", foundUser.get().username());
    }

    @Test
    void shouldCheckIfUsernameAndEmailExist() {

        User user = new User(
            UUID.randomUUID(),
            "mary",
            "mary@example.com",
            "$2a$12$exampleHashedPassword",
            true,
            Instant.now().getEpochSecond()
        );

        userRepository.save(user);

        assertTrue(userRepository.existsByUsername("mary"));
        assertTrue(userRepository.existsByEmail("mary@example.com"));

        assertFalse(userRepository.existsByUsername("unknown"));
        assertFalse(userRepository.existsByEmail("unknown@example.com"));
    }
}
