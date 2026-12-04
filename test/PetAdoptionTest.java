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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public class PetAdoptionTest {

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
        System.out.println("[PASS] " + msg);
    }

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("pet_adoption_v3_test_");
        try {
            PetDAO petDAO = new PetDAO(tempDir.resolve("pets.csv").toString());
            UserDAO userDAO = new UserDAO(tempDir.resolve("users.csv").toString());
            ActivityLogDAO logDAO = new ActivityLogDAO(tempDir.resolve("activity.log").toString());

            User shelter = userDAO.authenticate("shelter@gmail.com", "shelter123");
            User adopter = userDAO.authenticate("rahul@example.com", "adopter123");
            User admin = userDAO.authenticate("admin@pet.com", "admin123");
            assertTrue(shelter instanceof Shelter, "Shelter authentication succeeded");
            assertTrue(adopter instanceof Adopter, "Adopter authentication succeeded");
            assertTrue(admin instanceof Admin, "Admin authentication succeeded");
            assertTrue(userDAO.authenticate("admin@pet.com", "badpass") == null, "Invalid password rejected");

            User registered = userDAO.register("Ananya", "ananya@test.com", "ADOPTER", "pass1234");
            assertTrue(registered instanceof Adopter, "New Adopter self-registration succeeded");
            userDAO.changePassword("ananya@test.com", "pass1234", "newpass99");
            assertTrue(userDAO.authenticate("ananya@test.com", "newpass99") != null, "Password rotation succeeded");

            Pet p103 = new Pet(103, "Bruno", "Labrador", Pet.STATUS_AVAILABLE);
            petDAO.add(p103);
            assertTrue(((Adopter) adopter).applyForPet(p103), "Adopter apply transitions Available -> Pending");
            assertTrue(Pet.STATUS_PENDING.equals(p103.getStatus()), "Status is Pending");
            petDAO.update(p103);

            assertTrue(((Admin) admin).approvePet(p103), "Admin approve transitions Pending -> Adopted");
            assertTrue(Pet.STATUS_ADOPTED.equals(p103.getStatus()), "Status is Adopted");
            petDAO.update(p103);

            PetDAO reloadedPetDAO = new PetDAO(tempDir.resolve("pets.csv").toString());
            assertTrue(Pet.STATUS_ADOPTED.equals(reloadedPetDAO.getById(103).getStatus()), "Adopted state persisted on disk");

            boolean negBlocked = false;
            try { new Pet(-1, "X", "Dog", Pet.STATUS_AVAILABLE); } catch (IllegalArgumentException e) { negBlocked = true; }
            assertTrue(negBlocked, "Negative Pet ID rejected");
            assertTrue(!DatabaseConnection.isConfigured(), "No hardcoded DB credentials present");

            WebBridgeServer bridge = new WebBridgeServer(reloadedPetDAO, userDAO, logDAO, null);
            assertTrue(bridge.start(0), "WebBridgeServer started on ephemeral port");
            int port = bridge.getPort();
            HttpClient client = HttpClient.newHttpClient();

            HttpResponse<String> loginResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"shelter@gmail.com\",\"password\":\"shelter123\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertTrue(loginResp.statusCode() == 200 && loginResp.body().contains("\"SHELTER\""), "POST /api/auth/login returns 200 & role");
            String token = loginResp.body().split("\"token\":\"")[1].split("\"")[0];

            HttpResponse<String> createResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets"))
                            .header("Content-Type", "application/json")
                            .header("X-Session-Token", token)
                            .POST(HttpRequest.BodyPublishers.ofString("{\"id\":205,\"name\":\"Coco\",\"species\":\"Rabbit\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertTrue(createResp.statusCode() == 201 && reloadedPetDAO.getById(205) != null, "POST /api/pets creates pet (HTTP 201)");

            HttpResponse<String> putResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets"))
                            .header("Content-Type", "application/json")
                            .header("X-Session-Token", token)
                            .PUT(HttpRequest.BodyPublishers.ofString("{\"id\":205,\"name\":\"Coco Jr\",\"species\":\"Holland Lop\"}"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertTrue(putResp.statusCode() == 200 && "Coco Jr".equals(reloadedPetDAO.getById(205).getName()), "PUT /api/pets updates pet");

            HttpResponse<String> listResp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/pets?q=Coco")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertTrue(listResp.statusCode() == 200 && listResp.body().contains("Coco Jr"), "GET /api/pets?q=Coco returns filtered JSON");

            bridge.stop();
            System.out.println("ALL_V3_TESTS_PASSED");
        } finally {
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.deleteIfExists(p); } catch (Exception ignored) {} });
        }
    }
}
