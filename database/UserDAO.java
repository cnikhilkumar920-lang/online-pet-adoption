package database;

<<<<<<< HEAD
import core.Admin;
import core.Adopter;
import core.Shelter;
import core.User;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDAO implements DatabaseOperations<User> {

    private static final String DEFAULT_STORAGE_PATH = "data/users.csv";
    private final Path storagePath;
    private final boolean allowJdbc;
    private final ArrayList<User> userList = new ArrayList<>();
    private long lastLoadedMillis = -1L;
    private boolean jdbcTableReady = false;

    public UserDAO() { this(DEFAULT_STORAGE_PATH, true); }
    public UserDAO(String filePath) { this(filePath, false); }

    public UserDAO(String filePath, boolean allowJdbc) {
        this.storagePath = Paths.get(filePath);
        this.allowJdbc = allowJdbc;
        if (!tryInitJdbc()) loadFromFile();
    }

    private Connection openJdbcIfAvailable() {
        if (!allowJdbc || !DatabaseConnection.isConfigured()) return null;
        Connection con = DatabaseConnection.getConnection();
        if (con != null && !jdbcTableReady) {
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS users ("
                        + "email VARCHAR(120) PRIMARY KEY, "
                        + "name VARCHAR(80) NOT NULL, "
                        + "role VARCHAR(20) NOT NULL, "
                        + "salt VARCHAR(32) NOT NULL, "
                        + "password_hash VARCHAR(64) NOT NULL)");
                jdbcTableReady = true;
            } catch (SQLException e) {
                try { con.close(); } catch (SQLException ignored) {}
                return null;
            }
        }
        return con;
    }

    private boolean tryInitJdbc() {
        try (Connection con = openJdbcIfAvailable()) {
            if (con == null) return false;
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertJdbc(con, new Shelter("Happy Paws Shelter", "shelter@gmail.com", "a1b2c3d4e5f60718", "aa0d1f517c865ce745e666c94f499a3ff61a20081223972b6fbeab6ab2ba40e1"));
                    insertJdbc(con, new Adopter("Rahul", "rahul@example.com", "1827364554637281", "9f241d83c94d44968404616cb402c97d6869444307efea1e958d4d515240caaa"));
                    insertJdbc(con, new Admin("System Admin", "admin@pet.com", "9f8e7d6c5b4a3928", "343885a514bd743bc37754e61ef1b3b74108bfe063f2d40819f7e53254b42816"));
                }
            }
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private static void insertJdbc(Connection con, User u) throws SQLException {
        String sql = "INSERT INTO users (email, name, role, salt, password_hash) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getEmail());
            ps.setString(2, u.getName());
            ps.setString(3, u.getRole());
            ps.setString(4, u.getSalt());
            ps.setString(5, u.getPasswordHash());
            ps.executeUpdate();
        }
    }

    private synchronized void reloadIfChanged() {
        try {
            if (Files.exists(storagePath)) {
                long mod = Files.getLastModifiedTime(storagePath).toMillis();
                if (mod > lastLoadedMillis) loadFromFile();
            }
        } catch (IOException ignored) {}
    }

    public synchronized void loadFromFile() {
        userList.clear();
        if (!Files.exists(storagePath)) {
            seedDefaultUsers();
            saveToFile();
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(storagePath, StandardCharsets.UTF_8)) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                if (!headerSkipped) {
                    headerSkipped = true;
                    if (line.startsWith("name,")) continue;
                }
                if (line.trim().isEmpty()) continue;
                List<String> fields = parseCsvLine(line);
                if (fields.size() >= 5) {
                    User u = instantiateRoleUser(fields.get(0), fields.get(1), fields.get(2), fields.get(3), fields.get(4));
                    if (u != null) userList.add(u);
                }
            }
            lastLoadedMillis = Files.getLastModifiedTime(storagePath).toMillis();
        } catch (IOException e) {
            System.err.println("Failed to load users: " + e.getMessage());
        }
    }

    private void seedDefaultUsers() {
        userList.add(new Shelter("Happy Paws Shelter", "shelter@gmail.com", "a1b2c3d4e5f60718", "aa0d1f517c865ce745e666c94f499a3ff61a20081223972b6fbeab6ab2ba40e1"));
        userList.add(new Adopter("Rahul", "rahul@example.com", "1827364554637281", "9f241d83c94d44968404616cb402c97d6869444307efea1e958d4d515240caaa"));
        userList.add(new Admin("System Admin", "admin@pet.com", "9f8e7d6c5b4a3928", "343885a514bd743bc37754e61ef1b3b74108bfe063f2d40819f7e53254b42816"));
    }

    private synchronized void saveToFile() {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter writer = Files.newBufferedWriter(storagePath, StandardCharsets.UTF_8)) {
                writer.write("name,email,role,salt,passwordHash");
                writer.newLine();
                for (User u : userList) {
                    writer.write(escapeCsv(u.getName()) + "," + escapeCsv(u.getEmail()) + ","
                            + escapeCsv(u.getRole()) + "," + escapeCsv(u.getSalt()) + ","
                            + escapeCsv(u.getPasswordHash()));
                    writer.newLine();
                }
            }
            lastLoadedMillis = Files.getLastModifiedTime(storagePath).toMillis();
        } catch (IOException e) {
            System.err.println("Failed to save users: " + e.getMessage());
        }
    }

    public synchronized User authenticate(String email, String rawPassword) {
        if (email == null || rawPassword == null) return null;
        User user = findByEmail(email.trim().toLowerCase());
        if (user == null || user.getPasswordHash().isEmpty()) return null;
        String candidateHash = hashPassword(user.getSalt(), rawPassword);
        byte[] expectedBytes = user.getPasswordHash().getBytes(StandardCharsets.UTF_8);
        byte[] candidateBytes = candidateHash.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, candidateBytes) ? user : null;
    }

    public synchronized User register(String name, String email, String role, String rawPassword) {
        if (name == null || name.trim().length() < 2) {
            throw new IllegalArgumentException("Name must be at least 2 characters.");
        }
        if (email == null || !isValidEmail(email.trim())) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (findByEmail(normalizedEmail) != null) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
        String normalizedRole = (role == null) ? "" : role.trim().toUpperCase();
        if (!normalizedRole.equals("ADOPTER") && !normalizedRole.equals("SHELTER")) {
            throw new IllegalArgumentException("Self-registration is only available for ADOPTER or SHELTER roles.");
        }
        String salt = generateSalt();
        String hash = hashPassword(salt, rawPassword);
        User newUser = instantiateRoleUser(name.trim(), normalizedEmail, normalizedRole, salt, hash);
        add(newUser);
        return newUser;
    }

    public synchronized void changePassword(String email, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters.");
        }
        User verified = authenticate(email, currentPassword);
        if (verified == null) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        String newSalt = generateSalt();
        String newHash = hashPassword(newSalt, newPassword);
        verified.setCredentials(newSalt, newHash);
        update(verified);
    }

    public synchronized User findByEmail(String email) {
        if (email == null) return null;
        String target = email.trim().toLowerCase();
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                String sql = "SELECT name, email, role, salt, password_hash FROM users WHERE email=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, target);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return instantiateRoleUser(rs.getString("name"), rs.getString("email"),
                                    rs.getString("role"), rs.getString("salt"), rs.getString("password_hash"));
                        }
                    }
                }
                return null;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        for (User u : userList) {
            if (u.getEmail().equalsIgnoreCase(target)) return u;
        }
        return null;
    }

    @Override
    public synchronized void add(User user) {
        if (user == null) throw new IllegalArgumentException("User cannot be null.");
        if (findByEmail(user.getEmail()) != null) {
            throw new IllegalArgumentException("User already exists: " + user.getEmail());
        }
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                insertJdbc(con, user);
                return;
            }
        } catch (SQLException e) {
            throw new IllegalArgumentException("Database error adding user: " + e.getMessage(), e);
        }
        reloadIfChanged();
        userList.add(user);
        saveToFile();
    }

    @Override
    public synchronized void update(User updatedUser) {
        if (updatedUser == null) return;
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                String sql = "UPDATE users SET name=?, role=?, salt=?, password_hash=? WHERE email=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, updatedUser.getName());
                    ps.setString(2, updatedUser.getRole());
                    ps.setString(3, updatedUser.getSalt());
                    ps.setString(4, updatedUser.getPasswordHash());
                    ps.setString(5, updatedUser.getEmail());
                    ps.executeUpdate();
                }
                return;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        for (int i = 0; i < userList.size(); i++) {
            if (userList.get(i).getEmail().equalsIgnoreCase(updatedUser.getEmail())) {
                userList.set(i, updatedUser);
                saveToFile();
                return;
            }
        }
=======
import java.util.ArrayList;
import core.User;

public class UserDAO implements DatabaseOperations<User> {

    private ArrayList<User> userList = new ArrayList<>();

    @Override
    public void add(User user) {
        userList.add(user);
        System.out.println("User added: " + user);
    }

    @Override
    public void update(User updatedUser) {
        for (int i = 0; i < userList.size(); i++) {
            if (userList.get(i).getEmail().equals(updatedUser.getEmail())) {
                userList.set(i, updatedUser);
                System.out.println("User Updated Successfully!");
                return;
            }
        }
        System.out.println("User Not Found!");
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
    }

    @Override
    public void delete(int id) {
<<<<<<< HEAD
        throw new UnsupportedOperationException("Users are identified by email rather than numeric ID.");
    }

    @Override
    public User getById(int id) { return null; }

    public synchronized ArrayList<User> getAllUsers() {
        reloadIfChanged();
        return new ArrayList<>(userList);
    }

    public static boolean isValidEmail(String email) {
        if (email == null || email.isEmpty()) return false;
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        return at > 0 && dot > at + 1 && dot < email.length() - 1 && !email.contains(" ");
    }

    private static User instantiateRoleUser(String name, String email, String role, String salt, String hash) {
        if (role == null) return null;
        switch (role.trim().toUpperCase()) {
            case "ADOPTER": return new Adopter(name, email, salt, hash);
            case "SHELTER": return new Shelter(name, email, salt, hash);
            case "ADMIN": return new Admin(name, email, salt, hash);
            default: return null;
        }
    }

    private static String generateSalt() {
        SecureRandom rng = new SecureRandom();
        byte[] bytes = new byte[8];
        rng.nextBytes(bytes);
        return toHex(bytes);
    }

    public static String hashPassword(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((salt + ":" + password).getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String escapeCsv(String value) {
        if (value == null) return "";
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { current.append('"'); i++; }
                    else inQuotes = false;
                } else current.append(c);
            } else {
                if (c == '"') inQuotes = true;
                else if (c == ',') { result.add(current.toString()); current.setLength(0); }
                else current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }
}
=======
        // No user ID defined in User class (only name/email)
        System.out.println("Delete by ID not supported here!");
    }

    @Override
    public User getById(int id) {
        return null; // optional: implement based on role/email instead of ID
    }

    public ArrayList<User> getAllUsers() {
        return userList;
    }
}

>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
