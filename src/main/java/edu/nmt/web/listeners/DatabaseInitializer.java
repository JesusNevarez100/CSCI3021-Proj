package edu.nmt.web.listeners;

import edu.nmt.web.DatabaseConnection;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;

@WebListener
public class DatabaseInitializer implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            if (stream == null) throw new IllegalStateException("schema.sql is missing from the application");
            StringBuilder sql = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) sql.append(line).append('\n');
            }
            try (Connection connection = DatabaseConnection.getConnection(); Statement statement = connection.createStatement()) {
                for (String command : sql.toString().split(";")) {
                    if (!command.isBlank()) statement.execute(command);
                }
                // Safe, additive migrations for databases created from the earlier project schema.
                addColumnIfMissing(connection, "torrents", "archive_identifier", "TEXT");
                addColumnIfMissing(connection, "torrents", "license_url", "TEXT");
                addColumnIfMissing(connection, "torrents", "qbt_hash", "TEXT");
                statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_torrents_archive_identifier ON torrents(archive_identifier) WHERE archive_identifier IS NOT NULL");
            }
            event.getServletContext().log("SQLite schema initialized.");
        } catch (Exception e) {
            throw new IllegalStateException("Database initialization failed", e);
        }
    }

    private static void addColumnIfMissing(Connection connection, String table, String column, String type) throws Exception {
        boolean found = false;
        try (Statement inspect = connection.createStatement();
             var rs = inspect.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (column.equalsIgnoreCase(rs.getString("name"))) found = true;
        }
        if (!found) try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }
}
