package com.smartcampus.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Central JDBC configuration and one-time schema bootstrap.
 */
public final class Database {

    private static final String DEFAULT_URL =
            "jdbc:mysql://127.0.0.1:3307/smart_campus?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;
    private static volatile boolean bootstrapped;

    static {
        Properties properties = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            System.err.println("Could not read db.properties: " + e.getMessage());
        }
        URL = envOr("SMART_CAMPUS_DB_URL", properties.getProperty("db.url", DEFAULT_URL));
        USER = envOr("SMART_CAMPUS_DB_USER", properties.getProperty("db.user", "campus_app"));
        PASSWORD = envOr("SMART_CAMPUS_DB_PASSWORD", properties.getProperty("db.password", "campus123"));
    }

    private Database() {
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static synchronized void bootstrap() throws SQLException, IOException {
        if (bootstrapped) {
            return;
        }
        ensureDatabaseExists();
        runSchema();
        runMigrations();
        DemoData.seedIfNeeded();
        bootstrapped = true;
    }

    public static void verifyConnection() throws SQLException {
        try (Connection connection = getConnection()) {
            if (!connection.isValid(4)) {
                throw new SQLException("The database connection is not valid.");
            }
        }
    }

    public static String describeTarget() {
        try {
            java.net.URI uri = java.net.URI.create(URL.substring("jdbc:".length()));
            String path = uri.getPath() == null ? "" : uri.getPath().replace("/", "");
            return (uri.getHost() == null ? "localhost" : uri.getHost())
                    + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                    + (path.isBlank() ? "" : "/" + path)
                    + " (user " + USER + ")";
        } catch (RuntimeException e) {
            return URL;
        }
    }

    public static String getUrl() {
        return URL;
    }

    private static void ensureDatabaseExists() throws SQLException {
        try (Connection ignored = getConnection()) {
            return;
        } catch (SQLException firstFailure) {
            String databaseName = databaseName();
            if (databaseName == null) {
                throw firstFailure;
            }
            try (Connection server = DriverManager.getConnection(serverUrl(), USER, PASSWORD);
                 Statement statement = server.createStatement()) {
                statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + databaseName
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            } catch (SQLException createFailure) {
                createFailure.addSuppressed(firstFailure);
                throw new SQLException("Could not reach MySQL at " + describeTarget()
                        + ". Start the database with tools\\start-db.ps1, then try again.\n"
                        + createFailure.getMessage(), createFailure);
            }
            try (Connection ignored = getConnection()) {
                // Database now exists; verify it is reachable.
            } catch (SQLException retryFailure) {
                retryFailure.addSuppressed(firstFailure);
                throw retryFailure;
            }
        }
    }

    private static void runSchema() throws SQLException, IOException {
        String script = loadSchema();
        if (script == null) {
            throw new IOException("schema.sql was not found on the classpath.");
        }
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            for (String sql : script.split(";")) {
                String cleaned = stripComments(sql).trim();
                if (!cleaned.isEmpty()) {
                    statement.execute(cleaned);
                }
            }
        }
    }

    /**
     * Applies small in-place upgrades for databases created by older versions.
     * The schema script only creates missing tables, so new columns need this step.
     */
    private static void runMigrations() throws SQLException {
        try (Connection connection = getConnection()) {
            if (!columnExists(connection, "admins", "admin_role")) {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("ALTER TABLE admins ADD COLUMN admin_role "
                            + "ENUM('SUPER_ADMIN','SUB_ADMIN') NOT NULL DEFAULT 'SUB_ADMIN'");
                    statement.executeUpdate("UPDATE admins SET admin_role = 'SUPER_ADMIN' "
                            + "WHERE id = (SELECT id FROM (SELECT MIN(id) AS id FROM admins) first_admin)");
                }
            }
        }
    }

    private static boolean columnExists(Connection connection, String table, String column)
            throws SQLException {
        try (ResultSet columns = connection.getMetaData().getColumns(
                connection.getCatalog(), null, table, column)) {
            return columns.next();
        }
    }

    private static String loadSchema() throws IOException {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                return null;
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String stripComments(String sql) {
        StringBuilder builder = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                continue;
            }
            builder.append(line).append('\n');
        }
        return builder.toString();
    }

    private static String databaseName() {
        String withoutQuery = URL;
        int query = withoutQuery.indexOf('?');
        if (query >= 0) {
            withoutQuery = withoutQuery.substring(0, query);
        }
        int slash = withoutQuery.lastIndexOf('/');
        if (slash < 0 || slash == withoutQuery.length() - 1) {
            return null;
        }
        String name = withoutQuery.substring(slash + 1);
        return name.matches("[A-Za-z0-9_]+") ? name : null;
    }

    private static String serverUrl() {
        String url = URL;
        int query = url.indexOf('?');
        String queryPart = query >= 0 ? url.substring(query) : "";
        String withoutQuery = query >= 0 ? url.substring(0, query) : url;
        int slash = withoutQuery.lastIndexOf('/');
        if (slash < 0) {
            return url;
        }
        return withoutQuery.substring(0, slash + 1) + queryPart;
    }
}
