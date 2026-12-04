package servlet;

import core.JsonHelper;
import database.DatabaseConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Jakarta HTTP Servlet exposing active storage backend status (MySQL JDBC vs Local CSV).
 * Mapped to /api/status
 */
@WebServlet(name = "StatusServlet", urlPatterns = {"/api/status"})
public class StatusServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        String mode = JsonHelper.escape(DatabaseConnection.getStorageModeLabel());
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write("{\"success\":true,\"storageMode\":\"" + mode + "\"}");
    }
}
