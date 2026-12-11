package pharmacy.dao;

import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens the connection to MySQL. The default settings match sql/schema.sql.
 * If a file called db.properties is next to run.bat, its values replace the defaults
 * (host, port, database, user, password), for example when MySQL uses port 3307.
 */
public class DBConnection {

    private static final String HOST;
    private static final String PORT;
    private static final String DATABASE;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties settings = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            settings.load(in);
        } catch (Exception e) {
            // no file: use the defaults
        }
        HOST = settings.getProperty("host", "localhost");
        PORT = settings.getProperty("port", "3306");
        DATABASE = settings.getProperty("database", "pharmacy_db");
        USER = settings.getProperty("user", "pharmacy_user");
        PASSWORD = settings.getProperty("password", "pharmacy123");
    }

    private static String url() {
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kuala_Lumpur";
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(), USER, PASSWORD);
    }

    /** Where the program is connecting to (shown on the login screen). */
    public static String describeTarget() {
        return HOST + ":" + PORT + " / " + DATABASE;
    }

    /** Turns a database error into a short message that says what to do. */
    public static String friendlyMessage(Throwable error) {
        String text = String.valueOf(error.getMessage());
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
            text = text + " " + cause.getMessage();
        }
        String lower = text.toLowerCase();

        if (lower.contains("communications link failure") || lower.contains("connection refused")) {
            return "Cannot reach MySQL at " + HOST + ":" + PORT + ". Start the MySQL service "
                    + "(Windows Services > MySQL80 > Start) and check the port.";
        }
        if (lower.contains("unknown database")) {
            return "The database " + DATABASE + " does not exist. Run sql/schema.sql in MySQL Workbench first.";
        }
        if (lower.contains("access denied")) {
            return "MySQL refused the user " + USER + ". Run the whole sql/schema.sql again "
                    + "(it creates this user), or fix db.properties.";
        }
        if (lower.contains("public key retrieval")) {
            return "MySQL login problem (public key). Run in Workbench: ALTER USER '" + USER
                    + "'@'localhost' IDENTIFIED WITH mysql_native_password BY 'pharmacy123';";
        }
        if (lower.contains("doesn't exist") || lower.contains("unknown column")) {
            return "The database tables are old. Run the new sql/schema.sql in MySQL Workbench. (" + error.getMessage() + ")";
        }
        return error.getMessage();
    }
}
