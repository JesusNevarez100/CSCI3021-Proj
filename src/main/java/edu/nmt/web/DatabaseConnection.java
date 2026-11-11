package edu.nmt.web;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/*
    Handles the connections to the applications SQLite database.
    Provides a centralized method for obtaining the database connections.
*/
public class DatabaseConnection {

    // Location of SQLite Database.
    private static final String DB_URL = "jdbc:sqlite:database/torrent.db";

    // Establishes and returns the connection to the SQLite Database.
    public static Connection getConnection()
            throws SQLException {
        // Uses the JDBC driver to establish the database connection.
        return DriverManager.getConnection(DB_URL);
    }
}