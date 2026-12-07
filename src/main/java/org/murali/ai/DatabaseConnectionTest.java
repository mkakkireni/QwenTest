
package org.murali.ai;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnectionTest {

    private static final Dotenv dotenv = Dotenv.load();

    private static final String URL = dotenv.get("DB_URL");
    private static final String USER = dotenv.get("DB_USERNAME");
    private static final String PASSWORD = dotenv.get("DB_PASSWORD");

    public static void main(String[] args) {

        try (Connection connection =
                     DriverManager.getConnection(URL, USER, PASSWORD)) {

            System.out.println("Successfully connected to MySQL!");
            System.out.println("Database: "
                    + connection.getCatalog());
            System.out.println("Connection valid: "
                    + connection.isValid(2));

        } catch (SQLException e) {
            System.err.println("MySQL connection failed!");
            e.printStackTrace();
        }
    }
}
