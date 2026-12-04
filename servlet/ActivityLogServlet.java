package servlet;

import core.JsonHelper;
import database.ActivityLogDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "ActivityLogServlet", urlPatterns = {"/api/logs"})
public class ActivityLogServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json; charset=UTF-8");
        ActivityLogDAO logDAO = AppContextListener.getLogDAO(getServletContext());
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(JsonHelper.stringsToJson(logDAO.loadAll()));
    }
}
