package servlet;

import core.JsonHelper;
import core.User;
import database.ActivityLogDAO;
import database.UserDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

@WebServlet(name = "AuthServlet", urlPatterns = {"/api/auth/*"})
public class AuthServlet extends HttpServlet {

    public static final String SESSION_USER = "authenticatedUser";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute(SESSION_USER) : null;
        if (user == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write(JsonHelper.messageJson(false, "Not authenticated."));
            return;
        }
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write("{\"success\":true,\"user\":" + JsonHelper.userToJson(user) + "}");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String pathInfo = (req.getPathInfo() == null) ? "" : req.getPathInfo().toLowerCase();
        UserDAO userDAO = AppContextListener.getUserDAO(getServletContext());
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());

        if (pathInfo.endsWith("/logout")) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                User u = (User) session.getAttribute(SESSION_USER);
                if (u != null) logDAO.append("[SERVLET-AUTH] " + u.getName() + " logged out.");
                session.invalidate();
            }
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(JsonHelper.messageJson(true, "Logged out."));
            return;
        }

        Map<String, String> payload = readRequestMap(req);

        if (pathInfo.endsWith("/register")) {
            try {
                User created = userDAO.register(payload.get("name"), payload.get("email"), payload.get("role"), payload.get("password"));
                logDAO.append("[SERVLET-AUTH] Registered new " + created.getRole() + ": " + created.getEmail());
                resp.setStatus(HttpServletResponse.SC_CREATED);
                resp.getWriter().write("{\"success\":true,\"message\":\"Registration successful.\",\"user\":" + JsonHelper.userToJson(created) + "}");
            } catch (IllegalArgumentException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write(JsonHelper.messageJson(false, e.getMessage()));
            }
            return;
        }

        if (pathInfo.endsWith("/change-password")) {
            HttpSession session = req.getSession(false);
            User current = (session != null) ? (User) session.getAttribute(SESSION_USER) : null;
            if (current == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.getWriter().write(JsonHelper.messageJson(false, "Authentication required."));
                return;
            }
            try {
                userDAO.changePassword(current.getEmail(), payload.get("currentPassword"), payload.get("newPassword"));
                logDAO.append("[SERVLET-AUTH] " + current.getEmail() + " changed password.");
                resp.setStatus(HttpServletResponse.SC_OK);
                resp.getWriter().write(JsonHelper.messageJson(true, "Password updated successfully."));
            } catch (IllegalArgumentException e) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                resp.getWriter().write(JsonHelper.messageJson(false, e.getMessage()));
            }
            return;
        }

        String email = payload.getOrDefault("email", "").trim();
        String password = payload.getOrDefault("password", "");
        if (email.isEmpty() || password.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(JsonHelper.messageJson(false, "Email and password are required."));
            return;
        }

        User authenticated = userDAO.authenticate(email, password);
        if (authenticated == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write(JsonHelper.messageJson(false, "Invalid email or password."));
            return;
        }

        HttpSession session = req.getSession(true);
        session.setAttribute(SESSION_USER, authenticated);
        logDAO.append("[SERVLET-AUTH] " + authenticated.getName() + " logged in as " + authenticated.getRole());

        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write("{\"success\":true,\"user\":" + JsonHelper.userToJson(authenticated) + "}");
    }

    static Map<String, String> readRequestMap(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
        }
        Map<String, String> parsed = JsonHelper.parsePayload(sb.toString());
        req.getParameterMap().forEach((k, v) -> {
            if (v != null && v.length > 0 && !parsed.containsKey(k)) parsed.put(k, v[0]);
        });
        return parsed;
    }
}
