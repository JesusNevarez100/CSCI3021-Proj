package edu.nmt.web;

import edu.nmt.web.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;

/*
    Used to test the applications ability to connect to the SQLite Database.
    Establishes a connection using DatabaseConnection and
    prints a success message if successfully connected.
*/
public class DatabaseConnectionTest {

    public static void main(String[] args) {

        // Try to connect to SQLite Database
        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            // If succesfull, prints message.
            System.out.println(
                    "Successfully connected to SQLite!"
            );

        } catch (SQLException e) {
            // Otherwise, print error.
            e.printStackTrace();
        }
    }
}