package edu.nmt.web;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/*
    Handles the connections to the applications SQLite database.
    Provides a centralized method for obtaining the database connections.
*/
public class DatabaseConnection {

    // Location of SQLite Database. Using absolute path so need to switch over at some point
    private static final String DB_URL =
            "jdbc:sqlite:/home/titanslayer1104/school/2026-fall/cse321/CSCI3031-Proj/database/torrent.db";

    // Establishes and returns the connection to the SQLite Database.
    public static Connection getConnection()
            throws SQLException {

        try {
            // Explicitly load the SQLite JDBC driver.
            Class.forName("org.sqlite.JDBC");

        } catch (ClassNotFoundException exception) {

            throw new SQLException(
                    "SQLite JDBC driver could not be loaded.",
                    exception
            );
        }

        Connection connection =
                DriverManager.getConnection(DB_URL);

        try (Statement statement =
                     connection.createStatement()) {

            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }
}