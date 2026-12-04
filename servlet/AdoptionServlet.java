package servlet;

import core.Admin;
import core.Adopter;
import core.JsonHelper;
import core.NotificationThread;
import core.Pet;
import core.User;
import database.ActivityLogDAO;
import database.PetDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

@WebServlet(name = "AdoptionServlet", urlPatterns = {"/api/adoptions"})
public class AdoptionServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        User user = PetServlet.getAuthenticatedUser(req);
        if (user == null) { resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED); resp.getWriter().write(JsonHelper.messageJson(false, "Authentication required.")); return; }

        Map<String, String> payload = AuthServlet.readRequestMap(req);
        String action = payload.getOrDefault("action", "").trim().toLowerCase();
        int petId;
        try { petId = Integer.parseInt(payload.getOrDefault("petId", "").trim()); }
        catch (NumberFormatException e) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Valid numeric petId is required.")); return; }

        PetDAO petDAO = AppContextListener.getPetDAO(getServletContext());
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());
        Pet pet = petDAO.getById(petId);
        if (pet == null) { resp.setStatus(HttpServletResponse.SC_NOT_FOUND); resp.getWriter().write(JsonHelper.messageJson(false, "Pet #" + petId + " not found.")); return; }

        switch (action) {
            case "apply":
                if (!(user instanceof Adopter)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only ADOPTER accounts can apply.")); return; }
                if (!((Adopter) user).applyForPet(pet)) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Pet is not Available.")); return; }
                petDAO.update(pet);
                new NotificationThread("Adoption application for " + pet.getName() + " by " + user.getName()).start();
                logDAO.append("[SERVLET-ADOPTER] " + user.getName() + " applied for pet #" + petId + " (" + pet.getName() + ") -> Pending");
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().write("{\"success\":true,\"message\":\"Application submitted!\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
                break;
            case "withdraw":
                if (!(user instanceof Adopter)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only ADOPTER accounts can withdraw.")); return; }
                if (!Pet.STATUS_PENDING.equalsIgnoreCase(pet.getStatus()) || !user.getEmail().equalsIgnoreCase(pet.getApplicantEmail())) {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write(JsonHelper.messageJson(false, "Can only withdraw your own Pending applications."));
                    return;
                }
                pet.setStatus(Pet.STATUS_AVAILABLE);
                pet.setApplicantEmail("");
                petDAO.update(pet);
                logDAO.append("[SERVLET-ADOPTER] " + user.getName() + " withdrew application for pet #" + petId + " (" + pet.getName() + ") -> Available");
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().write("{\"success\":true,\"message\":\"Application withdrawn.\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
                break;
            case "approve":
                if (!(user instanceof Admin)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only ADMIN accounts can approve.")); return; }
                if (!((Admin) user).approvePet(pet)) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Only Pending applications can be approved.")); return; }
                petDAO.update(pet);
                new NotificationThread("Adoption approved for " + pet.getName()).start();
                logDAO.append("[SERVLET-ADMIN] " + user.getName() + " approved pet #" + petId + " (" + pet.getName() + ") -> Adopted");
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().write("{\"success\":true,\"message\":\"Adoption approved!\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
                break;
            case "reject":
                if (!(user instanceof Admin)) { resp.setStatus(HttpServletResponse.SC_FORBIDDEN); resp.getWriter().write(JsonHelper.messageJson(false, "Only ADMIN accounts can reject.")); return; }
                if (!((Admin) user).rejectPet(pet)) { resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); resp.getWriter().write(JsonHelper.messageJson(false, "Only Pending applications can be rejected.")); return; }
                petDAO.update(pet);
                new NotificationThread("Adoption rejected for " + pet.getName()).start();
                logDAO.append("[SERVLET-ADMIN] " + user.getName() + " rejected pet #" + petId + " (" + pet.getName() + ") -> Available");
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().write("{\"success\":true,\"message\":\"Application rejected.\",\"pet\":" + JsonHelper.petToJson(pet) + "}");
                break;
            default:
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write(JsonHelper.messageJson(false, "Action must be apply, withdraw, approve, or reject."));
        }
    }
}
