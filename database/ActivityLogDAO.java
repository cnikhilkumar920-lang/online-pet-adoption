package database;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDAO {

    private static final String DEFAULT_LOG_PATH = "data/activity.log";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Path logPath;
    private final boolean allowJdbc;
    private boolean jdbcTableReady = false;

    public ActivityLogDAO() { this(DEFAULT_LOG_PATH, true); }
    public ActivityLogDAO(String filePath) { this(filePath, false); }

    public ActivityLogDAO(String filePath, boolean allowJdbc) {
        this.logPath = Paths.get(filePath);
        this.allowJdbc = allowJdbc;
    }

    private Connection openJdbcIfAvailable() {
        if (!allowJdbc || !DatabaseConnection.isConfigured()) return null;
        Connection con = DatabaseConnection.getConnection();
        if (con != null && !jdbcTableReady) {
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS activity_logs ("
                        + "id INT AUTO_INCREMENT PRIMARY KEY, "
                        + "entry VARCHAR(500) NOT NULL)");
                jdbcTableReady = true;
            } catch (SQLException e) {
                try { con.close(); } catch (SQLException ignored) {}
                return null;
            }
        }
        return con;
    }

    public synchronized String append(String message) {
        String timestamped = "[" + LocalDateTime.now().format(FORMATTER) + "] " + message;
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO activity_logs (entry) VALUES (?)")) {
                    ps.setString(1, timestamped);
                    ps.executeUpdate();
                }
                return timestamped;
            }
        } catch (SQLException ignored) {}
        try {
            Path parent = logPath.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter writer = Files.newBufferedWriter(
                    logPath, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                writer.write(timestamped);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Failed to write activity log: " + e.getMessage());
        }
        return timestamped;
    }

    public synchronized List<String> loadAll() {
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                List<String> entries = new ArrayList<>();
                try (Statement st = con.createStatement();
                     ResultSet rs = st.executeQuery("SELECT entry FROM activity_logs ORDER BY id ASC")) {
                    while (rs.next()) entries.add(rs.getString("entry"));
                }
                return entries;
            }
        } catch (SQLException ignored) {}
        if (!Files.exists(logPath)) return new ArrayList<>();
        try {
            return Files.readAllLines(logPath, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }
}
