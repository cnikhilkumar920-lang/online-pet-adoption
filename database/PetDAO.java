package database;

<<<<<<< HEAD
import core.Pet;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PetDAO implements DatabaseOperations<Pet> {

    private static final String DEFAULT_STORAGE_PATH = "data/pets.csv";
    private final Path storagePath;
    private final boolean allowJdbc;
    private final ArrayList<Pet> petList = new ArrayList<>();
    private long lastLoadedMillis = -1L;
    private boolean jdbcTableReady = false;

    public PetDAO() { this(DEFAULT_STORAGE_PATH, true); }
    public PetDAO(String filePath) { this(filePath, false); }

    public PetDAO(String filePath, boolean allowJdbc) {
        this.storagePath = Paths.get(filePath);
        this.allowJdbc = allowJdbc;
        if (!tryInitJdbc()) loadFromFile();
    }

    private Connection openJdbcIfAvailable() {
        if (!allowJdbc || !DatabaseConnection.isConfigured()) return null;
        Connection con = DatabaseConnection.getConnection();
        if (con != null && !jdbcTableReady) {
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS pets ("
                        + "id INT PRIMARY KEY, "
                        + "name VARCHAR(60) NOT NULL, "
                        + "type VARCHAR(50) NOT NULL, "
                        + "status VARCHAR(20) NOT NULL DEFAULT 'Available', "
                        + "applicant_email VARCHAR(120) NOT NULL DEFAULT '')");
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
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM pets")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    insertJdbc(con, new Pet(101, "Tommy", "Dog", Pet.STATUS_AVAILABLE));
                    insertJdbc(con, new Pet(102, "Milo", "Cat", Pet.STATUS_AVAILABLE));
                }
            }
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private static void insertJdbc(Connection con, Pet pet) throws SQLException {
        String sql = "INSERT INTO pets (id, name, type, status, applicant_email) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, pet.getId());
            ps.setString(2, pet.getName());
            ps.setString(3, pet.getType());
            ps.setString(4, pet.getStatus());
            ps.setString(5, pet.getApplicantEmail());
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
        petList.clear();
        if (!Files.exists(storagePath)) {
            seedDefaultPets();
            saveToFile();
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(storagePath, StandardCharsets.UTF_8)) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                if (!headerSkipped) {
                    headerSkipped = true;
                    if (line.startsWith("id,")) continue;
                }
                if (line.trim().isEmpty()) continue;
                List<String> fields = parseCsvLine(line);
                if (fields.size() >= 4) {
                    try {
                        int id = Integer.parseInt(fields.get(0).trim());
                        petList.add(new Pet(id, fields.get(1), fields.get(2), fields.get(3),
                                fields.size() >= 5 ? fields.get(4) : ""));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
            lastLoadedMillis = Files.getLastModifiedTime(storagePath).toMillis();
        } catch (IOException e) {
            System.err.println("Failed to load pets: " + e.getMessage());
        }
    }

    private void seedDefaultPets() {
        petList.add(new Pet(101, "Tommy", "Dog", Pet.STATUS_AVAILABLE));
        petList.add(new Pet(102, "Milo", "Cat", Pet.STATUS_AVAILABLE));
    }

    private synchronized void saveToFile() {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter writer = Files.newBufferedWriter(storagePath, StandardCharsets.UTF_8)) {
                writer.write("id,name,type,status,applicantEmail");
                writer.newLine();
                for (Pet p : petList) {
                    writer.write(p.getId() + "," + escapeCsv(p.getName()) + ","
                            + escapeCsv(p.getType()) + "," + escapeCsv(p.getStatus()) + ","
                            + escapeCsv(p.getApplicantEmail()));
                    writer.newLine();
                }
            }
            lastLoadedMillis = Files.getLastModifiedTime(storagePath).toMillis();
        } catch (IOException e) {
            System.err.println("Failed to save pets: " + e.getMessage());
        }
    }

    public synchronized boolean existsById(int id) { return getById(id) != null; }

    @Override
    public synchronized void add(Pet pet) {
        if (pet == null) throw new IllegalArgumentException("Pet cannot be null.");
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                if (getById(pet.getId()) != null) {
                    throw new IllegalArgumentException("A pet with ID " + pet.getId() + " already exists.");
                }
                insertJdbc(con, pet);
                return;
            }
        } catch (SQLException e) {
            throw new IllegalArgumentException("Database error adding pet: " + e.getMessage(), e);
        }
        reloadIfChanged();
        if (getById(pet.getId()) != null) {
            throw new IllegalArgumentException("A pet with ID " + pet.getId() + " already exists.");
        }
        petList.add(pet);
        saveToFile();
    }

    public synchronized ArrayList<Pet> getAllPets() {
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                ArrayList<Pet> result = new ArrayList<>();
                try (Statement st = con.createStatement();
                     ResultSet rs = st.executeQuery("SELECT id, name, type, status, applicant_email FROM pets ORDER BY id ASC")) {
                    while (rs.next()) {
                        result.add(new Pet(rs.getInt("id"), rs.getString("name"),
                                rs.getString("type"), rs.getString("status"), rs.getString("applicant_email")));
                    }
                }
                return result;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        return new ArrayList<>(petList);
    }

    public synchronized List<Pet> searchPets(String query, String statusFilter) {
        String q = (query == null) ? "" : query.trim().toLowerCase();
        String st = (statusFilter == null) ? "" : statusFilter.trim();
        List<Pet> results = new ArrayList<>();
        for (Pet p : getAllPets()) {
            boolean matchesStatus = st.isEmpty() || st.equalsIgnoreCase("ALL") || p.getStatus().equalsIgnoreCase(st);
            boolean matchesQuery = q.isEmpty()
                    || String.valueOf(p.getId()).contains(q)
                    || p.getName().toLowerCase().contains(q)
                    || p.getType().toLowerCase().contains(q)
                    || p.getApplicantEmail().toLowerCase().contains(q);
            if (matchesStatus && matchesQuery) results.add(p);
        }
        return results;
    }

    @Override
    public synchronized void update(Pet pet) {
        if (pet == null) return;
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                String sql = "UPDATE pets SET name=?, type=?, status=?, applicant_email=? WHERE id=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, pet.getName());
                    ps.setString(2, pet.getType());
                    ps.setString(3, pet.getStatus());
                    ps.setString(4, pet.getApplicantEmail());
                    ps.setInt(5, pet.getId());
                    ps.executeUpdate();
                }
                return;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        for (int i = 0; i < petList.size(); i++) {
            if (petList.get(i).getId() == pet.getId()) {
                petList.set(i, pet);
                saveToFile();
=======
import java.util.ArrayList;
import core.Pet;

public class PetDAO implements DatabaseOperations<Pet> {
    // We use a static list so data persists while the app is running
    private static ArrayList<Pet> petList = new ArrayList<>();

    @Override
    public void add(Pet pet) {
        petList.add(pet);
        System.out.println("Pet added to memory: " + pet.getName());
    }

    public ArrayList<Pet> getAllPets() {
        return petList; // No SQL, no NullPointerException
    }

    @Override
    public void update(Pet pet) {
        for (int i = 0; i < petList.size(); i++) {
            if (petList.get(i).getId() == pet.getId()) {
                petList.set(i, pet);
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
                return;
            }
        }
    }

    @Override
<<<<<<< HEAD
    public synchronized void delete(int id) {
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM pets WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                return;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        if (petList.removeIf(p -> p.getId() == id)) saveToFile();
    }

    @Override
    public synchronized Pet getById(int id) {
        try (Connection con = openJdbcIfAvailable()) {
            if (con != null) {
                String sql = "SELECT id, name, type, status, applicant_email FROM pets WHERE id=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            return new Pet(rs.getInt("id"), rs.getString("name"),
                                    rs.getString("type"), rs.getString("status"), rs.getString("applicant_email"));
                        }
                    }
                }
                return null;
            }
        } catch (SQLException ignored) {}
        reloadIfChanged();
        for (Pet p : petList) {
            if (p.getId() == id) return p;
        }
        return null;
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
    public void delete(int id) {
        petList.removeIf(p -> p.getId() == id);
    }

    @Override
    public Pet getById(int id) {
        return petList.stream().filter(p -> p.getId() == id).findFirst().orElse(null);
    }
}
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
