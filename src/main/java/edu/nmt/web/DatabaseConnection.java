package edu.nmt.web;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Centralized SQLite connection factory. DB_PATH may point at a Docker volume. */
public final class DatabaseConnection {
    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        String configured = System.getenv().getOrDefault("DB_PATH", "./data/torrent.db");
        Path database = Path.of(configured).toAbsolutePath().normalize();
        try {
            Path parent = database.getParent();
            if (parent != null) Files.createDirectories(parent);
            Class.forName("org.sqlite.JDBC");
        } catch (Exception e) {
            throw new SQLException("Unable to initialize SQLite database at " + database, e);
        }

        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            statement.execute("PRAGMA journal_mode = WAL");
        }
        return connection;
    }
}
