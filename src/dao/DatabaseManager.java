package dao;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.InvalidPathException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
 
public final class DatabaseManager {
    private static final String CONFIG_PROPERTY = "werewolf.db.config";
    private static final String DEFAULT_CONFIG_RESOURCE = "/db.properties";

    private DatabaseManager() {
    }

    public static Connection getConnection() throws SQLException {
        Properties properties = loadProperties();
        String url = requiredProperty(properties, "db.url");
        String username = optionalProperty(properties, "db.user");
        if (username == null || username.trim().isEmpty()) {
            username = requiredProperty(properties, "db.username");
        } else {
            username = username.trim();
        }
        String password = properties.getProperty("db.password", "");
        return DriverManager.getConnection(url, username, password);
    }

    private static Properties loadProperties() throws SQLException {
        Properties properties = new Properties();
        String configuredPath = System.getProperty(CONFIG_PROPERTY);

        if (configuredPath != null && !configuredPath.trim().isEmpty()) {
            try (InputStream input = java.nio.file.Files.newInputStream(
                    java.nio.file.Paths.get(configuredPath))) {
                properties.load(input);
                return properties;
            } catch (IOException | InvalidPathException e) {
                throw new SQLException("Unable to read database configuration at " + configuredPath + ".", e);
            }
        }

        try (InputStream input = DatabaseManager.class.getResourceAsStream(DEFAULT_CONFIG_RESOURCE)) {
            if (input == null) {
                throw new SQLException(
                        "Database configuration is missing. Copy resources/db.properties.example "
                                + "to resources/db.properties, or set -D" + CONFIG_PROPERTY + ".");
            }
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new SQLException("Unable to read database configuration from the classpath.", e);
        }
    }

    private static String optionalProperty(Properties properties, String key) {
        return properties.getProperty(key);
    }

    private static String requiredProperty(Properties properties, String key) throws SQLException {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new SQLException("Missing required database configuration property: " + key + ".");
        }
        return value.trim();
    }
}
