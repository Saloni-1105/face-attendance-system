package com.attendance;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Gives other classes a connection to MySQL. The username and password are read from config.properties. */
public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/face_attendance";

    public static Connection getConnection() throws SQLException {
        Properties config = new Properties();
        try (FileInputStream in = new FileInputStream("config.properties")) {
            config.load(in);
        } catch (IOException e) {
            throw new SQLException("Could not read config.properties: " + e.getMessage());
        }

        String user = config.getProperty("db.user");
        String password = config.getProperty("db.password");
        if (user == null || password == null) {
            throw new SQLException("db.user or db.password is missing in config.properties");
        }
        return DriverManager.getConnection(URL, user, password);
    }
}