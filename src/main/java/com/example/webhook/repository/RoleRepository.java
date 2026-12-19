
package com.example.webhook.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.Role;

@Repository
public class RoleRepository {

    private final JdbcTemplate jdbcTemplate;

    public RoleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<Role> findByName(String name) {

        String sql = """
            SELECT id, name
            FROM roles
            WHERE name = ?
            """;

        return jdbcTemplate.query(
            sql,
            this::mapRowToRole,
            name
        ).stream().findFirst();
    }

    public List<Role> findAll() {

        String sql = """
            SELECT id, name
            FROM roles
            ORDER BY id
            """;

        return jdbcTemplate.query(
            sql,
            this::mapRowToRole
        );
    }

    private Role mapRowToRole(ResultSet resultSet, int rowNumber)
            throws SQLException {

        return new Role(
            resultSet.getLong("id"),
            resultSet.getString("name")
        );
    }
}
