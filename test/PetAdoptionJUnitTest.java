package test;

import core.Admin;
import core.Adopter;
import core.Pet;
import core.Shelter;
import core.User;
import core.WebBridgeServer;
import database.ActivityLogDAO;
import database.DatabaseConnection;
import database.PetDAO;
import database.UserDAO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Online Pet Adoption System — Core, DAO, Security & Servlet API Tests")
public class PetAdoptionJUnitTest {

    private Path tempDir;
    private PetDAO petDAO;
    private UserDAO userDAO;
    private ActivityLogDAO logDAO;

    @BeforeEach
    void setUp() throws Exception {
        tempDir = Files.createTempDirectory("pet_junit_");
        petDAO = new PetDAO(tempDir.resolve("pets.csv").toString());
        userDAO = new UserDAO(tempDir.resolve("users.csv").toString());
        logDAO = new ActivityLogDAO(tempDir.resolve("activity.log").toString());
    }

    @AfterEach
    void tearDown() throws Exception {
        if (tempDir != null && Files.exists(tempDir)) {
            Files.walk(tempDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                    });
        }
    }

    @Test
    @DisplayName("1. Demo role accounts authenticate with salted SHA-256 and reject bad passwords")
    void testRoleBasedAuthentication() {
        User shelter = userDAO.authenticate("shelter@gmail.com", "shelter123");
        User adopter = userDAO.authenticate("rahul@example.com", "adopter123");
        User admin = userDAO.authenticate("admin@pet.com", "admin123");

        assertInstanceOf(Shelter.class, shelter);
        assertInstanceOf(Adopter.class, adopter);
        assertInstanceOf(Admin.class, admin);
        assertNull(userDAO.authenticate("admin@pet.com", "wrong-password"));
        assertNull(userDAO.authenticate("unknown@pet.com", "admin123"));
    }

    @Test
    @DisplayName("2. Self-registration works for Adopter/Shelter and blocks Admin escalation")
    void testRegistrationAndRoleGuard() {
        User newAdopter = userDAO.register("Priya Sharma", "priya@example.com", "ADOPTER", "secure123");
        assertInstanceOf(Adopter.class, newAdopter);

        assertThrows(IllegalArgumentException.class,
                () -> userDAO.register("Duplicate", "priya@example.com", "ADOPTER", "secure123"));
        assertThrows(IllegalArgumentException.class,
                () -> userDAO.register("Escalator", "hack@example.com", "ADMIN", "secure123"));
    }

    @Test
    @DisplayName("3. Password rotation updates hash and persists across DAO restarts")
    void testPasswordRotationPersistence() {
        userDAO.register("Ananya", "ananya@test.com", "SHELTER", "initial123");
        userDAO.changePassword("ananya@test.com", "initial123", "rotated999");

        UserDAO reloaded = new UserDAO(tempDir.resolve("users.csv").toString());
        assertNull(reloaded.authenticate("ananya@test.com", "initial123"));
        assertNotNull(reloaded.authenticate("ananya@test.com", "rotated999"));
    }

    @Test
    @DisplayName("4. Adoption lifecycle transitions Available -> Pending -> Adopted and persists")
    void testAdoptionLifecycleAndPersistence() {
        Adopter adopter = (Adopter) userDAO.authenticate("rahul@example.com", "adopter123");
        Admin admin = (Admin) userDAO.authenticate("admin@pet.com", "admin123");

        Pet pet = new Pet(103, "Bruno", "Labrador", Pet.STATUS_AVAILABLE);
        petDAO.add(pet);

        assertTrue(adopter.applyForPet(pet));
        assertEquals(Pet.STATUS_PENDING, pet.getStatus());
        assertEquals("rahul@example.com", pet.getApplicantEmail());
        assertFalse(adopter.applyForPet(pet)); // Cannot re-apply when already Pending
        petDAO.update(pet);

        assertTrue(admin.approvePet(pet));
        assertEquals(Pet.STATUS_ADOPTED, pet.getStatus());
        petDAO.update(pet);

        PetDAO reloaded = new PetDAO(tempDir.resolve("pets.csv").toString());
        Pet persisted = reloaded.getById(103);
        assertNotNull(persisted);
        assertEquals(Pet.STATUS_ADOPTED, persisted.getStatus());
        assertEquals("rahul@example.com", persisted.getApplicantEmail());
    }

    @Test
    @DisplayName("5. Admin rejection reverts Pending -> Available and clears applicant")
    void testAdminRejectionFlow() {
        Adopter adopter = (Adopter) userDAO.authenticate("rahul@example.com", "adopter123");
        Admin admin = (Admin) userDAO.authenticate("admin@pet.com", "admin123");

        Pet tommy = petDAO.getById(101);
        assertNotNull(tommy);
        assertTrue(adopter.applyForPet(tommy));
        assertTrue(admin.rejectPet(tommy));
        assertEquals(Pet.STATUS_AVAILABLE, tommy.getStatus());
        assertEquals("", tommy.getApplicantEmail());
    }

    @Test
    @DisplayName("6. Input validation blocks invalid Pet IDs, duplicate IDs, and empty fields")
    void testInputValidation() {
        assertThrows(IllegalArgumentException.class, () -> new Pet(0, "Bad", "Dog", Pet.STATUS_AVAILABLE));
        assertThrows(IllegalArgumentException.class, () -> new Pet(-5, "Bad", "Dog", Pet.STATUS_AVAILABLE));
        assertThrows(IllegalArgumentException.class, () -> new Pet(200, "   ", "Dog", Pet.STATUS_AVAILABLE));
        assertThrows(IllegalArgumentException.class, () -> new Pet(200, "Rex", "", Pet.STATUS_AVAILABLE));
        assertThrows(IllegalArgumentException.class, () -> petDAO.add(new Pet(101, "Dup", "Dog", Pet.STATUS_AVAILABLE)));
    }

    @Test
    @DisplayName("7. Search and status filtering returns matching pets")
    void testSearchAndFilter() {
        petDAO.add(new Pet(104, "Coco", "Rabbit", Pet.STATUS_PENDING, "rahul@example.com"));
        List<Pet> rabbits = petDAO.searchPets("rabbit", "ALL");
        assertEquals(1, rabbits.size());
        assertEquals("Coco", rabbits.get(0).getName());

        List<Pet> pending = petDAO.searchPets("", Pet.STATUS_PENDING);
        assertEquals(1, pending.size());
        assertEquals(104, pending.get(0).getId());
    }

    @Test
    @DisplayName("8. Activity logs persist across restart")
    void testActivityLogPersistence() {
        logDAO.append("[ADMIN] Approved Bruno");
        ActivityLogDAO reloadedLogs = new ActivityLogDAO(tempDir.resolve("activity.log").toString());
        List<String> lines = reloadedLogs.loadAll();
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("Approved Bruno"));
    }

    @Test
    @DisplayName("9. DatabaseConnection contains no hardcoded credentials")
    void testNoHardcodedDbCredentials() {
        assertFalse(DatabaseConnection.isConfigured());
        assertNull(DatabaseConnection.getConnection());
    }

    @Test
    @DisplayName("10. Servlet / WebBridgeServer REST API end-to-end integration test")
    void testHttpApiEndpoints() throws Exception {
        WebBridgeServer bridge = new WebBridgeServer(petDAO, userDAO, logDAO, null);
        assertTrue(bridge.start(0));
        try {
            int port = bridge.getPort();
            HttpClient client = HttpClient.newHttpClient();

            // GET /api/status
            HttpResponse<String> statusResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/status")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, statusResp.statusCode());
            assertTrue(statusResp.body().contains("storageMode"));

            // POST /api/auth/login (Shelter)
            HttpResponse<String> loginResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"shelter@gmail.com\",\"password\":\"shelter123\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, loginResp.statusCode());
            String shelterToken = loginResp.body().split("\"token\":\"")[1].split("\"")[0];

            // POST /api/pets
            HttpResponse<String> addResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets"))
                            .header("Content-Type", "application/json")
                            .header("X-Session-Token", shelterToken)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"id\":301,\"name\":\"Snowy\",\"species\":\"Cat\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, addResp.statusCode());

            // PUT /api/pets
            HttpResponse<String> putResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets"))
                            .header("Content-Type", "application/json")
                            .header("X-Session-Token", shelterToken)
                            .PUT(HttpRequest.BodyPublishers.ofString("{\"id\":301,\"name\":\"Snowy Belle\",\"species\":\"Persian Cat\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, putResp.statusCode());
            assertEquals("Snowy Belle", petDAO.getById(301).getName());

            // GET /api/pets?q=Snowy
            HttpResponse<String> getResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets?q=Snowy")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, getResp.statusCode());
            assertTrue(getResp.body().contains("Snowy Belle"));

            // DELETE /api/pets?id=301
            HttpResponse<String> delResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets?id=301"))
                            .header("X-Session-Token", shelterToken)
                            .DELETE()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, delResp.statusCode());
            assertNull(petDAO.getById(301));
        } finally {
            bridge.stop();
        }
    }
}
