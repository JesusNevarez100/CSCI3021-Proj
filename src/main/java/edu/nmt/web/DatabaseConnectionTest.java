package edu.nmt.web;

import edu.nmt.web.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnectionTest {

    public static void main(String[] args) {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            System.out.println(
                    "Successfully connected to SQLite!"
            );

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}