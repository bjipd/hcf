
package com.example.webhook.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.webhook.model.User;
import com.example.webhook.model.Role;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean save(User user) {
        String sql = """
            INSERT INTO users (
                id,
                username,
                email,
                password_hash,
                enabled,
                created_at
            )
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            user.id().toString(),
            user.username(),
            user.email(),
            user.passwordHash(),
            user.enabled() ? 1 : 0,
            user.createdAt()
        );

        return rowsAffected == 1;
    }

    public boolean assignRole(UUID userId, Long roleId) {
        String sql = """
            INSERT OR IGNORE INTO user_roles (user_id, role_id)
            VALUES (?, ?)
            """;

        int rowsAffected = jdbcTemplate.update(
            sql,
            userId.toString(),
            roleId
        );

        return rowsAffected == 1;
    }

    public List<Role> findRolesByUserId(UUID userId) {
        String sql = """
            SELECT r.id, r.name
            FROM roles r
            INNER JOIN user_roles ur ON r.id = ur.role_id
            WHERE ur.user_id = ?
            ORDER BY r.id
            """;

        return jdbcTemplate.query(
            sql,
            (resultSet, rowNumber) -> new Role(
                resultSet.getLong("id"),
                resultSet.getString("name")
            ),
            userId.toString()
        );
    }


    public Optional<User> findByUsername(String username) {
        String sql = """
            SELECT id, username, email, password_hash, enabled, created_at
            FROM users
            WHERE username = ?
            """;

        return jdbcTemplate.query(
            sql,
            this::mapRowToUser,
            username
        ).stream().findFirst();
    }

    public Optional<User> findByEmail(String email) {
        String sql = """
            SELECT id, username, email, password_hash, enabled, created_at
            FROM users
            WHERE email = ?
            """;

        return jdbcTemplate.query(
            sql,
            this::mapRowToUser,
            email
        ).stream().findFirst();
    }

    public boolean existsByUsername(String username) {
        String sql = """
            SELECT EXISTS(
                SELECT 1 FROM users WHERE username = ?
            )
            """;

        Boolean exists = jdbcTemplate.queryForObject(
            sql,
            Boolean.class,
            username
        );

        return Boolean.TRUE.equals(exists);
    }

    public boolean existsByEmail(String email) {
        String sql = """
            SELECT EXISTS(
                SELECT 1 FROM users WHERE email = ?
            )
            """;

        Boolean exists = jdbcTemplate.queryForObject(
            sql,
            Boolean.class,
            email
        );

        return Boolean.TRUE.equals(exists);
    }

    private User mapRowToUser(ResultSet resultSet, int rowNumber)
            throws SQLException {

        return new User(
            UUID.fromString(resultSet.getString("id")),
            resultSet.getString("username"),
            resultSet.getString("email"),
            resultSet.getString("password_hash"),
            resultSet.getInt("enabled") == 1,
            resultSet.getLong("created_at")
        );
    }
}
