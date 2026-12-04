package database;

<<<<<<< HEAD
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

public class DatabaseConnection {

    private static final String PROPERTIES_FILE = "db.properties";

    private static String resolveConfig(String envKey, String propKey, Properties props) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.trim().isEmpty()) return envVal.trim();
        if (props != null) {
            String propVal = props.getProperty(propKey);
            if (propVal != null && !propVal.trim().isEmpty()) return propVal.trim();
        }
        return null;
    }

    private static Properties loadLocalProperties() {
        Path path = Paths.get(PROPERTIES_FILE);
        if (!Files.exists(path)) return null;
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(path.toFile())) {
            props.load(fis);
            return props;
        } catch (IOException e) {
            System.err.println("Could not read " + PROPERTIES_FILE + ": " + e.getMessage());
            return null;
        }
    }

    public static boolean isConfigured() {
        Properties props = loadLocalProperties();
        return resolveConfig("DB_URL", "db.url", props) != null
                && resolveConfig("DB_USER", "db.user", props) != null
                && resolveConfig("DB_PASSWORD", "db.password", props) != null;
    }

    public static Connection getConnection() {
        Properties props = loadLocalProperties();
        String url = resolveConfig("DB_URL", "db.url", props);
        String user = resolveConfig("DB_USER", "db.user", props);
        String password = resolveConfig("DB_PASSWORD", "db.password", props);
        if (url == null || user == null || password == null) return null;
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (Exception e) {
            System.err.println("DB Connection Error: " + e.getMessage());
            return null;
        }
    }

    public static String getStorageModeLabel() {
        if (!isConfigured()) return "Local Persistent CSV (data/)";
        try (Connection con = getConnection()) {
            if (con != null && !con.isClosed()) {
                return "MySQL JDBC (" + con.getMetaData().getDatabaseProductName() + ")";
            }
        } catch (Exception ignored) {}
        return "Local Persistent CSV (MySQL fallback)";
    }
}
=======
import java.sql.Connection;
import java.sql.DriverManager;

public class DatabaseConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/pet_adoption_db";
    private static final String USER = "root";
    private static final String PASSWORD = "sastra@123";

    // Common connection method for all DAOs
    public static Connection getConnection() {
        Connection con = null;
        try {
            con = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("✔ Database Connected!");
        } catch (Exception e) {
            System.out.println("❌ DB Error: " + e.getMessage());
        }
        return con;
    }
}
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
