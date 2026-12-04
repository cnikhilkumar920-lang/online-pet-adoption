package servlet;

import core.JsonHelper;
import core.Pet;
import core.Shelter;
import core.User;
import database.ActivityLogDAO;
import database.PetDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet(name = "PetServlet", urlPatterns = {"/api/pets"})
public class PetServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        PetDAO petDAO = AppContextListener.getPetDAO(getServletContext());
        List<Pet> pets = petDAO.searchPets(req.getParameter("q"), req.getParameter("status"));
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(JsonHelper.petsToJson(pets));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        User user = getAuthenticatedUser(req);
        if (user == null) { resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED); resp.getWriter().write(JsonHelper.messageJson(false, "Authentication required.")); return; }
        if (!(user instanceof Shelter)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only SHELTER accounts can list pets.")); return; }

        PetDAO petDAO = AppContextListener.getPetDAO(getServletContext());
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());
        Map<String, String> payload = AuthServlet.readRequestMap(req);

        int id;
        try { id = Integer.parseInt(payload.getOrDefault("id", "").trim()); }
        catch (NumberFormatException e) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Pet ID must be a valid positive integer.")); return; }
        String name = payload.getOrDefault("name", "").trim();
        String species = payload.getOrDefault("species", "").trim();
        if (id <= 0 || petDAO.existsById(id) || name.length() < 2 || name.length() > 50 || !species.matches("[a-zA-Z\\s-]{2,40}")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(JsonHelper.messageJson(false, "Invalid or duplicate pet details."));
            return;
        }
        Pet pet = new Pet(id, name, species, Pet.STATUS_AVAILABLE);
        petDAO.add(pet);
        ((Shelter) user).listPet(pet);
        logDAO.append("[SERVLET-SHELTER] " + user.getName() + " listed pet #" + id + " (" + name + " - " + species + ")");
        resp.setStatus(HttpServletResponse.SC_CREATED);
        resp.getWriter().write("{\"success\":true,\"pet\":" + JsonHelper.petToJson(pet) + "}");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        User user = getAuthenticatedUser(req);
        if (user == null) { resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED); resp.getWriter().write(JsonHelper.messageJson(false, "Authentication required.")); return; }
        if (!(user instanceof Shelter)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only SHELTER accounts can update pets.")); return; }

        PetDAO petDAO = AppContextListener.getPetDAO(getServletContext());
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());
        Map<String, String> payload = AuthServlet.readRequestMap(req);

        int id;
        try { id = Integer.parseInt(payload.getOrDefault("id", "").trim()); }
        catch (NumberFormatException e) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Valid Pet ID is required.")); return; }
        Pet target = petDAO.getById(id);
        if (target == null) { resp.setStatus(HttpServletResponse.SC_NOT_FOUND); resp.getWriter().write(JsonHelper.messageJson(false, "Pet #" + id + " not found.")); return; }
        String name = payload.getOrDefault("name", "").trim();
        String species = payload.getOrDefault("species", "").trim();
        if (name.length() < 2 || name.length() > 50 || !species.matches("[a-zA-Z\\s-]{2,40}")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(JsonHelper.messageJson(false, "Invalid pet name or species."));
            return;
        }
        target.setName(name);
        target.setType(species);
        petDAO.update(target);
        logDAO.append("[SERVLET-SHELTER] " + user.getName() + " updated pet #" + id + " (" + name + " - " + species + ")");
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write("{\"success\":true,\"pet\":" + JsonHelper.petToJson(target) + "}");
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        User user = getAuthenticatedUser(req);
        if (user == null) { resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED); resp.getWriter().write(JsonHelper.messageJson(false, "Authentication required.")); return; }
        if (!(user instanceof Shelter)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only SHELTER accounts can remove pets.")); return; }

        int id;
        try { id = Integer.parseInt(req.getParameter("id")); }
        catch (Exception e) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Valid numeric id query parameter required.")); return; }

        PetDAO petDAO = AppContextListener.getPetDAO(getServletContext());
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());
        Pet target = petDAO.getById(id);
        if (target == null) { resp.setStatus(HttpServletResponse.SC_NOT_FOUND); resp.getWriter().write(JsonHelper.messageJson(false, "Pet #" + id + " not found.")); return; }
        if (!Pet.STATUS_AVAILABLE.equalsIgnoreCase(target.getStatus())) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Only Available pets can be removed.")); return; }

        petDAO.delete(id);
        logDAO.append("[SERVLET-SHELTER] " + user.getName() + " removed pet #" + id + " (" + target.getName() + ")");
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(JsonHelper.messageJson(true, "Pet removed."));
    }

    static User getAuthenticatedUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return (session != null) ? (User) session.getAttribute(AuthServlet.SESSION_USER) : null;
    }
}
