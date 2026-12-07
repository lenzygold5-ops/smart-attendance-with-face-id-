package com.smartcampus.dao;

import com.smartcampus.db.Database;
import com.smartcampus.model.Admin;
import com.smartcampus.model.AdminRole;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data access for administrator accounts.
 * Handles both super-admins and sub-admins stored in the {@code admins} table.
 */
public class AdminDAO {

    /** Looks up an admin by username or email address. */
    public Optional<Admin> findByIdentifier(String identifier) throws SQLException {
        String sql = "SELECT * FROM admins WHERE username = ? OR email = ?";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            String value = identifier == null ? "" : identifier.trim();
            statement.setString(1, value);
            statement.setString(2, value);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Loads an admin by primary key. */
    public Optional<Admin> findById(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM admins WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Lists every admin, super-admins first and then alphabetically. */
    public List<Admin> findAll() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT * FROM admins ORDER BY admin_role, fullname")) {
            List<Admin> admins = new ArrayList<>();
            while (rs.next()) {
                admins.add(map(rs));
            }
            return admins;
        }
    }

    /** Counts all administrator accounts. */
    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM admins")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Returns true when the username is already taken. */
    public boolean usernameExists(String username) throws SQLException {
        return exists("SELECT COUNT(*) FROM admins WHERE username = ?", username);
    }

    /** Returns true when the email is already registered to an admin. */
    public boolean emailExists(String email) throws SQLException {
        return exists("SELECT COUNT(*) FROM admins WHERE email = ?", email);
    }

    /** Shared duplicate-check helper used by the username/email lookups. */
    private boolean exists(String sql, String value) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Creates a sub-admin account using the default role. */
    public int create(String username, String fullname, String email, String passwordHash) throws SQLException {
        return create(username, fullname, email, passwordHash, AdminRole.SUB_ADMIN);
    }

    /** Creates an admin with an explicit role and returns the generated id. */
    public int create(String username, String fullname, String email, String passwordHash,
                      AdminRole role) throws SQLException {
        String sql = "INSERT INTO admins (username, fullname, email, password, admin_role) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            statement.setString(2, fullname);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            statement.setString(5, (role == null ? AdminRole.SUB_ADMIN : role).databaseValue());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("The administrator was created but no ID was returned.");
        }
    }

    /** Promotes an existing account to full super-admin rights. */
    public void promoteToSuperAdmin(String username) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE admins SET admin_role = 'SUPER_ADMIN' WHERE username = ?")) {
            statement.setString(1, username);
            statement.executeUpdate();
        }
    }

    /** Deletes a sub-admin only; super-admin rows are protected by the SQL filter. */
    public boolean deleteSubAdmin(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM admins WHERE id = ? AND admin_role = 'SUB_ADMIN'")) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    /** Unconditionally deletes an admin row (maintenance/cleanup use only). */
    public boolean deleteById(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM admins WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    /** Maps the current result-set row to an {@link Admin}. */
    private Admin map(ResultSet rs) throws SQLException {
        LocalDateTime created = rs.getTimestamp("created_at") == null
                ? null : rs.getTimestamp("created_at").toLocalDateTime();
        return new Admin(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("fullname"),
                rs.getString("email"),
                rs.getString("password"),
                AdminRole.fromDatabase(rs.getString("admin_role")),
                created
        );
    }
}
