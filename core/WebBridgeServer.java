package core;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import database.ActivityLogDAO;
import database.DatabaseConnection;
import database.PetDAO;
import database.UserDAO;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

public class WebBridgeServer {

    private final PetDAO petDAO;
    private final UserDAO userDAO;
    private final ActivityLogDAO activityLogDAO;
    private final Runnable onDataChangedCallback;
    private final Map<String, User> sessions = new ConcurrentHashMap<>();

    private HttpServer server;
    private int port;

    public WebBridgeServer(PetDAO petDAO, UserDAO userDAO, ActivityLogDAO activityLogDAO, Runnable onDataChangedCallback) {
        this.petDAO = petDAO;
        this.userDAO = userDAO;
        this.activityLogDAO = activityLogDAO;
        this.onDataChangedCallback = onDataChangedCallback;
    }

    public synchronized boolean start(int preferredPort) {
        if (server != null) return true;
        try {
            server = HttpServer.create(new InetSocketAddress(preferredPort), 0);
            this.port = server.getAddress().getPort();
            server.setExecutor(Executors.newCachedThreadPool());

            server.createContext("/", this::handleIndex);
            server.createContext("/api/status", this::handleStatus);
            server.createContext("/api/auth/login", this::handleLogin);
            server.createContext("/api/auth/register", this::handleRegister);
            server.createContext("/api/auth/change-password", this::handleChangePassword);
            server.createContext("/api/auth/logout", this::handleLogout);
            server.createContext("/api/auth/me", this::handleMe);
            server.createContext("/api/pets", this::handlePets);
            server.createContext("/api/adoptions", this::handleAdoptions);
            server.createContext("/api/logs", this::handleLogs);

            server.start();
            System.out.println("Web Portal (Servlet Bridge) running at http://localhost:" + this.port);
            return true;
        } catch (IOException e) {
            System.err.println("Could not start WebBridgeServer on port " + preferredPort + ": " + e.getMessage());
            server = null;
            return false;
        }
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public boolean isRunning() { return server != null; }
    public int getPort() { return port; }

    private void handleIndex(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "Method not allowed"));
            return;
        }
        Path htmlPath = Paths.get("webapp/index.html");
        byte[] bytes = Files.exists(htmlPath)
                ? Files.readAllBytes(htmlPath)
                : "<html><body><h2>Online Pet Adoption Servlet API Active</h2></body></html>".getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void handleStatus(HttpExchange ex) throws IOException {
        String mode = JsonHelper.escape(DatabaseConnection.getStorageModeLabel());
        sendJson(ex, 200, "{\"success\":true,\"storageMode\":\"" + mode + "\"}");
    }

    private void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "POST required"));
            return;
        }
        Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
        String email = data.getOrDefault("email", "").trim();
        String password = data.getOrDefault("password", "");
        if (email.isEmpty() || password.isEmpty()) {
            sendJson(ex, 400, JsonHelper.messageJson(false, "Email and password are required."));
            return;
        }
        User user = userDAO.authenticate(email, password);
        if (user == null) {
            sendJson(ex, 401, JsonHelper.messageJson(false, "Invalid email or password."));
            return;
        }
        String token = UUID.randomUUID().toString();
        sessions.put(token, user);
        ex.getResponseHeaders().add("Set-Cookie", "PET_SESSION=" + token + "; Path=/; HttpOnly");
        notifyChange("[SERVLET-AUTH] " + user.getName() + " logged in via Web Portal (" + user.getRole() + ").");
        sendJson(ex, 200, "{\"success\":true,\"token\":\"" + token + "\",\"user\":" + JsonHelper.userToJson(user) + "}");
    }

    private void handleRegister(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "POST required"));
            return;
        }
        Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
        try {
            User created = userDAO.register(data.get("name"), data.get("email"), data.get("role"), data.get("password"));
            notifyChange("[SERVLET-AUTH] New " + created.getRole() + " registered: " + created.getEmail());
            sendJson(ex, 201, "{\"success\":true,\"message\":\"Account registered successfully.\",\"user\":"
                    + JsonHelper.userToJson(created) + "}");
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, JsonHelper.messageJson(false, e.getMessage()));
        }
    }

    private void handleChangePassword(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "POST required"));
            return;
        }
        User user = getSessionUser(ex);
        if (user == null) {
            sendJson(ex, 401, JsonHelper.messageJson(false, "Authentication required."));
            return;
        }
        Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
        try {
            userDAO.changePassword(user.getEmail(), data.get("currentPassword"), data.get("newPassword"));
            notifyChange("[SERVLET-AUTH] " + user.getEmail() + " updated account password.");
            sendJson(ex, 200, JsonHelper.messageJson(true, "Password updated successfully."));
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, JsonHelper.messageJson(false, e.getMessage()));
        }
    }

    private void handleLogout(HttpExchange ex) throws IOException {
        String token = extractSessionToken(ex);
        if (token != null) {
            User removed = sessions.remove(token);
            if (removed != null) {
                notifyChange("[SERVLET-AUTH] " + removed.getName() + " logged out from Web Portal.");
            }
        }
        ex.getResponseHeaders().add("Set-Cookie", "PET_SESSION=; Path=/; Max-Age=0");
        sendJson(ex, 200, JsonHelper.messageJson(true, "Logged out."));
    }

    private void handleMe(HttpExchange ex) throws IOException {
        User user = getSessionUser(ex);
        if (user == null) {
            sendJson(ex, 401, JsonHelper.messageJson(false, "Not authenticated."));
            return;
        }
        sendJson(ex, 200, "{\"success\":true,\"user\":" + JsonHelper.userToJson(user) + "}");
    }

    private void handlePets(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        if ("GET".equals(method)) {
            Map<String, String> query = JsonHelper.parsePayload(ex.getRequestURI().getRawQuery());
            List<Pet> pets = petDAO.searchPets(query.get("q"), query.get("status"));
            sendJson(ex, 200, JsonHelper.petsToJson(pets));
            return;
        }

        User user = getSessionUser(ex);
        if (user == null) {
            sendJson(ex, 401, JsonHelper.messageJson(false, "Authentication required."));
            return;
        }
        if (!(user instanceof Shelter)) {
            sendJson(ex, 403, JsonHelper.messageJson(false, "Only SHELTER accounts can manage pets."));
            return;
        }

        if ("POST".equals(method)) {
            Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
            int id;
            try {
                id = Integer.parseInt(data.getOrDefault("id", "").trim());
            } catch (NumberFormatException e) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Pet ID must be a valid positive integer."));
                return;
            }
            String name = data.getOrDefault("name", "").trim();
            String species = data.getOrDefault("species", "").trim();
            if (id <= 0 || petDAO.existsById(id)) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Pet ID must be positive and unique."));
                return;
            }
            if (name.length() < 2 || name.length() > 50 || !species.matches("[a-zA-Z\\s-]{2,40}")) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Invalid pet name or species."));
                return;
            }
            Pet pet = new Pet(id, name, species, Pet.STATUS_AVAILABLE);
            petDAO.add(pet);
            ((Shelter) user).listPet(pet);
            notifyChange("[SERVLET-SHELTER] " + user.getName() + " listed pet #" + id + " (" + name + " - " + species + ")");
            sendJson(ex, 201, "{\"success\":true,\"pet\":" + JsonHelper.petToJson(pet) + "}");
        } else if ("PUT".equals(method)) {
            Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
            int id;
            try {
                id = Integer.parseInt(data.getOrDefault("id", "").trim());
            } catch (NumberFormatException e) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Valid Pet ID is required."));
                return;
            }
            Pet target = petDAO.getById(id);
            if (target == null) {
                sendJson(ex, 404, JsonHelper.messageJson(false, "Pet #" + id + " not found."));
                return;
            }
            String name = data.getOrDefault("name", "").trim();
            String species = data.getOrDefault("species", "").trim();
            if (name.length() < 2 || name.length() > 50 || !species.matches("[a-zA-Z\\s-]{2,40}")) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Invalid pet name or species."));
                return;
            }
            target.setName(name);
            target.setType(species);
            petDAO.update(target);
            notifyChange("[SERVLET-SHELTER] " + user.getName() + " updated pet #" + id + " (" + name + " - " + species + ")");
            sendJson(ex, 200, "{\"success\":true,\"pet\":" + JsonHelper.petToJson(target) + "}");
        } else if ("DELETE".equals(method)) {
            Map<String, String> query = JsonHelper.parsePayload(ex.getRequestURI().getRawQuery());
            int id;
            try {
                id = Integer.parseInt(query.getOrDefault("id", ""));
            } catch (NumberFormatException e) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Invalid pet ID."));
                return;
            }
            Pet target = petDAO.getById(id);
            if (target == null) {
                sendJson(ex, 404, JsonHelper.messageJson(false, "Pet #" + id + " not found."));
                return;
            }
            if (!Pet.STATUS_AVAILABLE.equalsIgnoreCase(target.getStatus())) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Only Available pets can be removed."));
                return;
            }
            petDAO.delete(id);
            notifyChange("[SERVLET-SHELTER] " + user.getName() + " removed pet #" + id + " (" + target.getName() + ")");
            sendJson(ex, 200, JsonHelper.messageJson(true, "Pet removed."));
        } else {
            sendJson(ex, 405, JsonHelper.messageJson(false, "Unsupported HTTP method."));
        }
    }

    private void handleAdoptions(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "POST required"));
            return;
        }
        User user = getSessionUser(ex);
        if (user == null) {
            sendJson(ex, 401, JsonHelper.messageJson(false, "Authentication required."));
            return;
        }
        Map<String, String> data = JsonHelper.parsePayload(readBody(ex));
        String action = data.getOrDefault("action", "").trim().toLowerCase();
        int petId;
        try {
            petId = Integer.parseInt(data.getOrDefault("petId", "").trim());
        } catch (NumberFormatException e) {
            sendJson(ex, 400, JsonHelper.messageJson(false, "Valid numeric petId is required."));
            return;
        }
        Pet pet = petDAO.getById(petId);
        if (pet == null) {
            sendJson(ex, 404, JsonHelper.messageJson(false, "Pet #" + petId + " not found."));
            return;
        }

        if ("apply".equals(action)) {
            if (!(user instanceof Adopter)) {
                sendJson(ex, 403, JsonHelper.messageJson(false, "Only ADOPTER accounts can apply."));
                return;
            }
            if (!((Adopter) user).applyForPet(pet)) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Pet is not Available."));
                return;
            }
            petDAO.update(pet);
            new NotificationThread("Adoption application for " + pet.getName() + " by " + user.getName()).start();
            notifyChange("[SERVLET-ADOPTER] " + user.getName() + " applied for pet #" + petId + " (" + pet.getName() + ") -> Pending");
            sendJson(ex, 200, "{\"success\":true,\"message\":\"Application submitted!\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
        } else if ("withdraw".equals(action)) {
            if (!(user instanceof Adopter)) {
                sendJson(ex, 403, JsonHelper.messageJson(false, "Only ADOPTER accounts can withdraw."));
                return;
            }
            if (!Pet.STATUS_PENDING.equalsIgnoreCase(pet.getStatus())
                    || !user.getEmail().equalsIgnoreCase(pet.getApplicantEmail())) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Can only withdraw your own Pending applications."));
                return;
            }
            pet.setStatus(Pet.STATUS_AVAILABLE);
            pet.setApplicantEmail("");
            petDAO.update(pet);
            notifyChange("[SERVLET-ADOPTER] " + user.getName() + " withdrew application for pet #" + petId + " (" + pet.getName() + ") -> Available");
            sendJson(ex, 200, "{\"success\":true,\"message\":\"Application withdrawn.\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
        } else if ("approve".equals(action)) {
            if (!(user instanceof Admin)) {
                sendJson(ex, 403, JsonHelper.messageJson(false, "Only ADMIN accounts can approve."));
                return;
            }
            if (!((Admin) user).approvePet(pet)) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Only Pending applications can be approved."));
                return;
            }
            petDAO.update(pet);
            new NotificationThread("Adoption approved for " + pet.getName()).start();
            notifyChange("[SERVLET-ADMIN] " + user.getName() + " approved pet #" + petId + " (" + pet.getName() + ") -> Adopted");
            sendJson(ex, 200, "{\"success\":true,\"message\":\"Adoption approved!\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
        } else if ("reject".equals(action)) {
            if (!(user instanceof Admin)) {
                sendJson(ex, 403, JsonHelper.messageJson(false, "Only ADMIN accounts can reject."));
                return;
            }
            if (!((Admin) user).rejectPet(pet)) {
                sendJson(ex, 400, JsonHelper.messageJson(false, "Only Pending applications can be rejected."));
                return;
            }
            petDAO.update(pet);
            new NotificationThread("Adoption rejected for " + pet.getName()).start();
            notifyChange("[SERVLET-ADMIN] " + user.getName() + " rejected pet #" + petId + " (" + pet.getName() + ") -> Available");
            sendJson(ex, 200, "{\"success\":true,\"message\":\"Application rejected.\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
        } else {
            sendJson(ex, 400, JsonHelper.messageJson(false, "Invalid action."));
        }
    }

    private void handleLogs(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonHelper.messageJson(false, "GET required"));
            return;
        }
        sendJson(ex, 200, JsonHelper.stringsToJson(activityLogDAO.loadAll()));
    }

    private User getSessionUser(HttpExchange ex) {
        String token = extractSessionToken(ex);
        return (token == null) ? null : sessions.get(token);
    }

    private String extractSessionToken(HttpExchange ex) {
        Headers headers = ex.getRequestHeaders();
        String auth = headers.getFirst("X-Session-Token");
        if (auth != null && !auth.trim().isEmpty()) return auth.trim();
        List<String> cookies = headers.get("Cookie");
        if (cookies != null) {
            for (String header : cookies) {
                for (String part : header.split(";")) {
                    String trimmed = part.trim();
                    if (trimmed.startsWith("PET_SESSION=")) return trimmed.substring("PET_SESSION=".length());
                }
            }
        }
        return null;
    }

    private void notifyChange(String logMsg) {
        activityLogDAO.append(logMsg);
        if (onDataChangedCallback != null) onDataChangedCallback.run();
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
