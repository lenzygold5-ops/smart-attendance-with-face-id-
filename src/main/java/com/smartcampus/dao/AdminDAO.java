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

public class AdminDAO {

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

    public Optional<Admin> findById(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM admins WHERE id = ?")) {
            statement.setInt(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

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

    public int count() throws SQLException {
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM admins")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public boolean usernameExists(String username) throws SQLException {
        return exists("SELECT COUNT(*) FROM admins WHERE username = ?", username);
    }

    public boolean emailExists(String email) throws SQLException {
        return exists("SELECT COUNT(*) FROM admins WHERE email = ?", email);
    }

    private boolean exists(String sql, String value) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int create(String username, String fullname, String email, String passwordHash) throws SQLException {
        return create(username, fullname, email, passwordHash, AdminRole.SUB_ADMIN);
    }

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

    public void promoteToSuperAdmin(String username) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE admins SET admin_role = 'SUPER_ADMIN' WHERE username = ?")) {
            statement.setString(1, username);
            statement.executeUpdate();
        }
    }

    public boolean deleteSubAdmin(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM admins WHERE id = ? AND admin_role = 'SUB_ADMIN'")) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean deleteById(int id) throws SQLException {
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM admins WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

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
