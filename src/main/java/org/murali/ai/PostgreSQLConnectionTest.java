
package org.murali.ai;

import io.github.cdimascio.dotenv.Dotenv;

import java.sql.Connection;
import java.sql.DriverManager;

public class PostgreSQLConnectionTest {

    public static void main(String[] args) {

        Dotenv dotenv = Dotenv.load();

        String url = dotenv.get("PG_URL");
        String username = dotenv.get("PG_USERNAME");
        String password = dotenv.get("PG_PASSWORD");

        try (Connection connection =
                     DriverManager.getConnection(url, username, password)) {

            System.out.println("PostgreSQL connection successful!");
            System.out.println("Database: "
                    + connection.getCatalog());
            System.out.println("Connected: "
                    + !connection.isClosed());

        } catch (Exception e) {
            System.err.println("PostgreSQL connection failed!");
            e.printStackTrace();
        }
    }
}
