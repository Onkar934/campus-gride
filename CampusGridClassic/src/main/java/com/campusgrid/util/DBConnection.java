package com.campusgrid.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** One place that knows how to reach MySQL. The details come from db.properties (not committed to Git). */
public class DBConnection {
    private static String url;
    private static String user;
    private static String password;

    static {
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            Properties p = new Properties();
            if (in != null) p.load(in);
            url = p.getProperty("url", "jdbc:mysql://localhost:3306/campusgrid_classic?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
            user = p.getProperty("user", "root");
            password = System.getenv("DB_PASSWORD") != null ? System.getenv("DB_PASSWORD") : p.getProperty("password", "");
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
