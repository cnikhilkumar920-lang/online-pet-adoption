package servlet;

import database.ActivityLogDAO;
import database.PetDAO;
import database.UserDAO;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String ATTR_PET_DAO = "petDAO";
    public static final String ATTR_USER_DAO = "userDAO";
    public static final String ATTR_LOG_DAO = "activityLogDAO";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        ctx.setAttribute(ATTR_PET_DAO, new PetDAO());
        ctx.setAttribute(ATTR_USER_DAO, new UserDAO());
        ctx.setAttribute(ATTR_LOG_DAO, new ActivityLogDAO());
    }

    public static PetDAO getPetDAO(ServletContext ctx) {
        PetDAO dao = (PetDAO) ctx.getAttribute(ATTR_PET_DAO);
        if (dao == null) { dao = new PetDAO(); ctx.setAttribute(ATTR_PET_DAO, dao); }
        return dao;
    }

    public static UserDAO getUserDAO(ServletContext ctx) {
        UserDAO dao = (UserDAO) ctx.getAttribute(ATTR_USER_DAO);
        if (dao == null) { dao = new UserDAO(); ctx.setAttribute(ATTR_USER_DAO, dao); }
        return dao;
    }

    public static ActivityLogDAO getLogDAO(ServletContext ctx) {
        ActivityLogDAO dao = (ActivityLogDAO) ctx.getAttribute(ATTR_LOG_DAO);
        if (dao == null) { dao = new ActivityLogDAO(); ctx.setAttribute(ATTR_LOG_DAO, dao); }
        return dao;
    }
}
