
package com.example.webhook.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class RoleRepositoryTest {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void shouldFindAdminRole() {

        var role = roleRepository.findByName("ROLE_ADMIN");

        assertTrue(role.isPresent());
        assertEquals("ROLE_ADMIN", role.get().name());
    }

    @Test
    void shouldFindUserRole() {

        var role = roleRepository.findByName("ROLE_USER");

        assertTrue(role.isPresent());
        assertEquals("ROLE_USER", role.get().name());
    }

    @Test
    void shouldFindAllRoles() {

        var roles = roleRepository.findAll();

        assertEquals(2, roles.size());
    }
}
