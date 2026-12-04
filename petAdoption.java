<<<<<<< HEAD
import core.Admin;
import core.Adopter;
import core.NotificationThread;
import core.Pet;
import core.Shelter;
import core.User;
import core.WebBridgeServer;
import database.ActivityLogDAO;
import database.DatabaseConnection;
import database.PetDAO;
import database.UserDAO;
import ui.ModernUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * PawConnect - Online Pet Adoption System (Modern Swing Desktop UI + Embedded Servlet Bridge).
 */
public class petAdoption {

    private final PetDAO petDAO;
    private final UserDAO userDAO;
    private final ActivityLogDAO activityLogDAO;
    private final WebBridgeServer webBridgeServer;

    private User currentUser;
    private JFrame authFrame;
    private JFrame mainFrame;

    // Dashboard components
    private JTable petTable;
    private DefaultTableModel tableModel;
    private ModernUI.ModernTextField searchField;
    private String activeStatusFilter = "ALL";
    private ModernUI.ModernButton btnFilterAll, btnFilterAvail, btnFilterPend, btnFilterAdopt;

    private ModernUI.StatCard cardTotal, cardAvail, cardPend, cardAdopt;
    private ModernUI.AdoptionRatioBar ratioBar;
    private JLabel ratioTextLabel;

    private JTextArea logArea;
    private ModernUI.ModernTextField logSearchField;
    private JLabel toastLabel;
    private Timer toastTimer;

    private CardLayout contentCards;
    private JPanel contentPanel;
    private ModernUI.NavButton navPets, navLogs;
    private JLabel pageTitleLabel, pageSubtitleLabel;

    public petAdoption() {
        this.petDAO = new PetDAO();
        this.userDAO = new UserDAO();
        this.activityLogDAO = new ActivityLogDAO();
        this.webBridgeServer = new WebBridgeServer(petDAO, userDAO, activityLogDAO, () ->
                SwingUtilities.invokeLater(() -> {
                    if (tableModel != null) refreshTableData();
                    if (logArea != null) loadExistingLogs();
                })
        );
        if (!webBridgeServer.start(8080)) {
            webBridgeServer.start(0);
        }
        showAuthWindow();
    }

    // =========================================================================
    // 1. MODERN SPLIT-SCREEN AUTHENTICATION WINDOW (LOGIN + REGISTER)
    // =========================================================================
    private void showAuthWindow() {
        if (mainFrame != null) {
            mainFrame.dispose();
            mainFrame = null;
        }
        authFrame = new JFrame("PawConnect — Online Pet Adoption System");
        authFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        authFrame.setSize(940, 590);
        authFrame.setMinimumSize(new Dimension(840, 540));
        authFrame.setLayout(new GridLayout(1, 2));

        // --- LEFT HERO PANEL ---
        ModernUI.GradientPanel hero = new ModernUI.GradientPanel(new Color(15, 23, 42), new Color(49, 46, 129));
        hero.setLayout(new BorderLayout());
        hero.setBorder(new EmptyBorder(42, 40, 36, 40));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandRow.setOpaque(false);
        brandRow.add(new ModernUI.PawEmblem(44, ModernUI.PRIMARY, Color.WHITE));
        JLabel brandName = new JLabel("PawConnect");
        brandName.setFont(new Font(ModernUI.FONT_FAMILY, Font.BOLD, 24));
        brandName.setForeground(Color.WHITE);
        brandRow.add(brandName);

        JPanel heroBody = new JPanel();
        heroBody.setOpaque(false);
        heroBody.setLayout(new BoxLayout(heroBody, BoxLayout.Y_AXIS));
        heroBody.add(Box.createVerticalStrut(34));

        JLabel headline = new JLabel("<html>Every pet deserves a<br>verified, loving home.</html>");
        headline.setFont(new Font(ModernUI.FONT_FAMILY, Font.BOLD, 28));
        headline.setForeground(Color.WHITE);
        headline.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroBody.add(headline);
        heroBody.add(Box.createVerticalStrut(14));

        JLabel desc = new JLabel("<html>Role-based desktop & Jakarta Servlet portal connecting<br>Shelters, Adopters, and Admins with real-time persistence.</html>");
        desc.setFont(ModernUI.FONT_BODY);
        desc.setForeground(new Color(203, 213, 225));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroBody.add(desc);
        heroBody.add(Box.createVerticalStrut(28));

        String[] bullets = {
                "Verified Available -> Pending -> Adopted workflow",
                "Salted SHA-256 role-based authentication",
                "Dual-mode MySQL JDBC & persistent local storage",
                "Live Servlet Web Portal synced with Swing GUI"
        };
        for (String b : bullets) {
            JLabel item = new JLabel("  •  " + b);
            item.setFont(ModernUI.FONT_BODY);
            item.setForeground(new Color(226, 232, 240));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            heroBody.add(item);
            heroBody.add(Box.createVerticalStrut(8));
        }

        JPanel heroFooter = new JPanel();
        heroFooter.setOpaque(false);
        heroFooter.setLayout(new BoxLayout(heroFooter, BoxLayout.Y_AXIS));
        ModernUI.PillLabel storagePill = new ModernUI.PillLabel(
                "Storage: " + DatabaseConnection.getStorageModeLabel(),
                new Color(255, 255, 255, 28), Color.WHITE);
        storagePill.setAlignmentX(Component.LEFT_ALIGNMENT);
        heroFooter.add(storagePill);
        if (webBridgeServer.isRunning()) {
            heroFooter.add(Box.createVerticalStrut(8));
            ModernUI.PillLabel webPill = new ModernUI.PillLabel(
                    "Web Servlet Portal: http://localhost:" + webBridgeServer.getPort(),
                    new Color(16, 185, 129, 45), new Color(209, 250, 229));
            webPill.setAlignmentX(Component.LEFT_ALIGNMENT);
            heroFooter.add(webPill);
        }

        hero.add(brandRow, BorderLayout.NORTH);
        hero.add(heroBody, BorderLayout.CENTER);
        hero.add(heroFooter, BorderLayout.SOUTH);

        // --- RIGHT AUTH CARD ---
        JPanel rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(Color.WHITE);
        rightWrapper.setBorder(new EmptyBorder(32, 44, 32, 44));

        // Segmented Mode Tabs (Sign In / Create Account)
        JPanel tabBar = new JPanel(new GridLayout(1, 2, 8, 0));
        tabBar.setOpaque(false);
        ModernUI.ModernButton tabLogin = ModernUI.primary("Sign In");
        ModernUI.ModernButton tabRegister = ModernUI.outline("Create Account");
        tabBar.add(tabLogin);
        tabBar.add(tabRegister);

        JLabel authAlert = new JLabel(" ");
        authAlert.setFont(ModernUI.FONT_SMALL_B);
        authAlert.setBorder(new EmptyBorder(6, 10, 6, 10));
        authAlert.setOpaque(true);
        authAlert.setVisible(false);

        CardLayout authCards = new CardLayout();
        JPanel formStack = new JPanel(authCards);
        formStack.setOpaque(false);

        // --- SIGN IN FORM ---
        JPanel loginForm = new JPanel();
        loginForm.setOpaque(false);
        loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));
        loginForm.setBorder(new EmptyBorder(18, 0, 0, 0));

        JLabel loginTitle = new JLabel("Welcome back");
        loginTitle.setFont(ModernUI.FONT_TITLE);
        loginTitle.setForeground(ModernUI.TEXT_PRIMARY);
        loginTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel loginSub = new JLabel("Sign in to access your role-specific adoption portal.");
        loginSub.setFont(ModernUI.FONT_SUBTITLE);
        loginSub.setForeground(ModernUI.TEXT_SECONDARY);
        loginSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernTextField emailField = new ModernUI.ModernTextField("name@example.com", 20);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernPasswordField passField = new ModernUI.ModernPasswordField("Enter your password", 20);
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passField.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernButton btnSignIn = ModernUI.primary("Sign In to Portal");
        btnSignIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnSignIn.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Quick-Fill Demo Role Pills (great for live demo & evaluation)
        JLabel demoLbl = new JLabel("QUICK-FILL DEMO ACCOUNTS");
        demoLbl.setFont(ModernUI.FONT_SMALL_B);
        demoLbl.setForeground(ModernUI.TEXT_SECONDARY);
        demoLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel demoRow = new JPanel(new GridLayout(1, 3, 8, 0));
        demoRow.setOpaque(false);
        demoRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        demoRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernButton fillShelter = ModernUI.subtle("Shelter");
        ModernUI.ModernButton fillAdopter = ModernUI.subtle("Adopter");
        ModernUI.ModernButton fillAdmin   = ModernUI.subtle("Admin");
        fillShelter.setFont(ModernUI.FONT_SMALL_B);
        fillAdopter.setFont(ModernUI.FONT_SMALL_B);
        fillAdmin.setFont(ModernUI.FONT_SMALL_B);
        fillShelter.addActionListener(e -> { emailField.setText("shelter@gmail.com"); passField.setText("shelter123"); authAlert.setVisible(false); });
        fillAdopter.addActionListener(e -> { emailField.setText("rahul@example.com"); passField.setText("adopter123"); authAlert.setVisible(false); });
        fillAdmin.addActionListener(e ->   { emailField.setText("admin@pet.com");     passField.setText("admin123");   authAlert.setVisible(false); });
        demoRow.add(fillShelter);
        demoRow.add(fillAdopter);
        demoRow.add(fillAdmin);

        loginForm.add(loginTitle);
        loginForm.add(Box.createVerticalStrut(4));
        loginForm.add(loginSub);
        loginForm.add(Box.createVerticalStrut(22));
        loginForm.add(makeFieldLabel("Email Address"));
        loginForm.add(Box.createVerticalStrut(5));
        loginForm.add(emailField);
        loginForm.add(Box.createVerticalStrut(14));
        loginForm.add(makeFieldLabel("Password"));
        loginForm.add(Box.createVerticalStrut(5));
        loginForm.add(passField);
        loginForm.add(Box.createVerticalStrut(20));
        loginForm.add(btnSignIn);
        loginForm.add(Box.createVerticalStrut(26));
        loginForm.add(demoLbl);
        loginForm.add(Box.createVerticalStrut(8));
        loginForm.add(demoRow);

        Runnable doLogin = () -> {
            String email = emailField.getText().trim();
            String pwd = new String(passField.getPassword());
            if (email.isEmpty() || pwd.isEmpty()) {
                showInlineAlert(authAlert, "Please enter both email and password.", true);
                return;
            }
            User u = userDAO.authenticate(email, pwd);
            if (u == null) {
                showInlineAlert(authAlert, "Invalid email or password. Try a demo role below.", true);
                return;
            }
            this.currentUser = u;
            authFrame.dispose();
            authFrame = null;
            createAndShowDashboard();
        };
        btnSignIn.addActionListener(e -> doLogin.run());
        passField.addActionListener(e -> doLogin.run());

        // --- REGISTER FORM ---
        JPanel regForm = new JPanel();
        regForm.setOpaque(false);
        regForm.setLayout(new BoxLayout(regForm, BoxLayout.Y_AXIS));
        regForm.setBorder(new EmptyBorder(14, 0, 0, 0));

        JLabel regTitle = new JLabel("Create an account");
        regTitle.setFont(ModernUI.FONT_TITLE);
        regTitle.setForeground(ModernUI.TEXT_PRIMARY);
        regTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernTextField regName = new ModernUI.ModernTextField("Full Name", 20);
        regName.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regName.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernTextField regEmail = new ModernUI.ModernTextField("you@example.com", 20);
        regEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        JComboBox<String> regRole = new JComboBox<>(new String[]{"ADOPTER", "SHELTER"});
        regRole.setFont(ModernUI.FONT_BODY);
        regRole.setBackground(Color.WHITE);
        regRole.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regRole.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernPasswordField regPass = new ModernUI.ModernPasswordField("Minimum 6 characters", 20);
        regPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regPass.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernPasswordField regConfirm = new ModernUI.ModernPasswordField("Confirm password", 20);
        regConfirm.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        regConfirm.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernButton btnRegister = ModernUI.success("Create Account");
        btnRegister.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnRegister.setAlignmentX(Component.LEFT_ALIGNMENT);

        regForm.add(regTitle);
        regForm.add(Box.createVerticalStrut(12));
        regForm.add(makeFieldLabel("Full Name"));
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(regName);
        regForm.add(Box.createVerticalStrut(10));
        regForm.add(makeFieldLabel("Email Address"));
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(regEmail);
        regForm.add(Box.createVerticalStrut(10));
        regForm.add(makeFieldLabel("Account Role"));
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(regRole);
        regForm.add(Box.createVerticalStrut(10));
        regForm.add(makeFieldLabel("Password"));
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(regPass);
        regForm.add(Box.createVerticalStrut(10));
        regForm.add(makeFieldLabel("Confirm Password"));
        regForm.add(Box.createVerticalStrut(4));
        regForm.add(regConfirm);
        regForm.add(Box.createVerticalStrut(16));
        regForm.add(btnRegister);

        btnRegister.addActionListener(e -> {
            String p1 = new String(regPass.getPassword());
            String p2 = new String(regConfirm.getPassword());
            if (!p1.equals(p2)) {
                showInlineAlert(authAlert, "Passwords do not match.", true);
                return;
            }
            try {
                User created = userDAO.register(regName.getText(), regEmail.getText(), (String) regRole.getSelectedItem(), p1);
                activityLogDAO.append("[AUTH] New " + created.getRole() + " account registered: " + created.getEmail());
                emailField.setText(created.getEmail());
                passField.setText("");
                authCards.show(formStack, "LOGIN");
                tabLogin.setColors(ModernUI.PRIMARY, ModernUI.PRIMARY_HOVER, Color.WHITE, null);
                tabRegister.setColors(Color.WHITE, new Color(241, 245, 249), ModernUI.TEXT_PRIMARY, ModernUI.BORDER_SUBTLE);
                showInlineAlert(authAlert, "Account created! Please sign in now.", false);
            } catch (IllegalArgumentException ex) {
                showInlineAlert(authAlert, ex.getMessage(), true);
            }
        });

        formStack.add(loginForm, "LOGIN");
        formStack.add(regForm, "REGISTER");

        tabLogin.addActionListener(e -> {
            authAlert.setVisible(false);
            authCards.show(formStack, "LOGIN");
            tabLogin.setColors(ModernUI.PRIMARY, ModernUI.PRIMARY_HOVER, Color.WHITE, null);
            tabRegister.setColors(Color.WHITE, new Color(241, 245, 249), ModernUI.TEXT_PRIMARY, ModernUI.BORDER_SUBTLE);
        });
        tabRegister.addActionListener(e -> {
            authAlert.setVisible(false);
            authCards.show(formStack, "REGISTER");
            tabRegister.setColors(ModernUI.PRIMARY, ModernUI.PRIMARY_HOVER, Color.WHITE, null);
            tabLogin.setColors(Color.WHITE, new Color(241, 245, 249), ModernUI.TEXT_PRIMARY, ModernUI.BORDER_SUBTLE);
        });

        JPanel rightTop = new JPanel(new BorderLayout(0, 12));
        rightTop.setOpaque(false);
        rightTop.add(tabBar, BorderLayout.NORTH);
        rightTop.add(authAlert, BorderLayout.SOUTH);

        rightWrapper.add(rightTop, BorderLayout.NORTH);
        rightWrapper.add(formStack, BorderLayout.CENTER);

        authFrame.add(hero);
        authFrame.add(rightWrapper);
        authFrame.setLocationRelativeTo(null);
        authFrame.setVisible(true);
    }

    private void showInlineAlert(JLabel label, String msg, boolean isError) {
        label.setText(msg);
        label.setBackground(isError ? ModernUI.DANGER_BG : ModernUI.SUCCESS_BG);
        label.setForeground(isError ? ModernUI.DANGER_HOVER : ModernUI.SUCCESS_DARK);
        label.setVisible(true);
    }

    private JLabel makeFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(ModernUI.FONT_SMALL_B);
        lbl.setForeground(ModernUI.TEXT_PRIMARY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        return lbl;
    }

    // =========================================================================
    // 2. MODERN SAAS DASHBOARD MAIN FRAME
    // =========================================================================
    private void createAndShowDashboard() {
        mainFrame = new JFrame("PawConnect — " + currentUser.getRole() + " Portal");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(1220, 740);
        mainFrame.setMinimumSize(new Dimension(1020, 640));
        mainFrame.setLayout(new BorderLayout());
        mainFrame.getContentPane().setBackground(ModernUI.BG_CANVAS);

        // --- LEFT SIDEBAR ---
        JPanel sidebar = buildSidebar();
        mainFrame.add(sidebar, BorderLayout.WEST);

        // --- RIGHT WORKSPACE ---
        JPanel workspace = new JPanel(new BorderLayout(0, 16));
        workspace.setBackground(ModernUI.BG_CANVAS);
        workspace.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Top Bar
        workspace.add(buildTopHeader(), BorderLayout.NORTH);

        // Center Content Stack (Pets View / Activity Log View)
        contentCards = new CardLayout();
        contentPanel = new JPanel(contentCards);
        contentPanel.setOpaque(false);

        contentPanel.add(buildPetsView(), "PETS");
        contentPanel.add(buildLogsView(), "LOGS");

        workspace.add(contentPanel, BorderLayout.CENTER);
        mainFrame.add(workspace, BorderLayout.CENTER);

        loadExistingLogs();
        appendPersistentLog("[AUTH] " + currentUser.getName() + " logged in as " + currentUser.getRole() + ".");
        refreshTableData();

        mainFrame.setLocationRelativeTo(null);
        mainFrame.setVisible(true);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(246, 0));
        sidebar.setBackground(ModernUI.BG_SIDEBAR);
        sidebar.setBorder(new EmptyBorder(22, 16, 20, 16));

        // Top: Brand + User Profile Card
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel brandRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandRow.setOpaque(false);
        brandRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandRow.add(new ModernUI.PawEmblem(34, ModernUI.PRIMARY, Color.WHITE));
        JLabel title = new JLabel("PawConnect");
        title.setFont(new Font(ModernUI.FONT_FAMILY, Font.BOLD, 18));
        title.setForeground(Color.WHITE);
        brandRow.add(title);
        top.add(brandRow);
        top.add(Box.createVerticalStrut(22));

        // Profile Mini Card
        ModernUI.RoundedPanel profileCard = new ModernUI.RoundedPanel(12, ModernUI.BG_SIDEBAR_HOV, new Color(51, 65, 85));
        profileCard.setLayout(new BorderLayout(10, 2));
        profileCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        profileCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
        profileCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        String initials = getInitials(currentUser.getName());
        JLabel avatar = new JLabel(initials, SwingConstants.CENTER) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                ModernUI.enableAA(g2);
                g2.setColor(ModernUI.PRIMARY);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setPreferredSize(new Dimension(38, 38));
        avatar.setForeground(Color.WHITE);
        avatar.setFont(ModernUI.FONT_BOLD);

        JPanel infoCol = new JPanel();
        infoCol.setOpaque(false);
        infoCol.setLayout(new BoxLayout(infoCol, BoxLayout.Y_AXIS));
        JLabel uName = new JLabel(currentUser.getName());
        uName.setFont(ModernUI.FONT_BOLD);
        uName.setForeground(Color.WHITE);
        JLabel uRole = new JLabel(currentUser.getRole() + " PORTAL");
        uRole.setFont(ModernUI.FONT_SMALL_B);
        uRole.setForeground(new Color(165, 180, 252));
        infoCol.add(uName);
        infoCol.add(Box.createVerticalStrut(2));
        infoCol.add(uRole);

        profileCard.add(avatar, BorderLayout.WEST);
        profileCard.add(infoCol, BorderLayout.CENTER);
        top.add(profileCard);
        top.add(Box.createVerticalStrut(24));

        // Navigation Label + Buttons
        JLabel navHeading = new JLabel("WORKSPACE");
        navHeading.setFont(ModernUI.FONT_SMALL_B);
        navHeading.setForeground(new Color(100, 116, 139));
        navHeading.setBorder(new EmptyBorder(0, 12, 8, 0));
        navHeading.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(navHeading);

        navPets = new ModernUI.NavButton("  Pet Directory & Stats");
        navLogs = new ModernUI.NavButton("  Activity Audit Log");
        ModernUI.NavButton navWeb = new ModernUI.NavButton("  Open Servlet Web Portal");
        navPets.setActive(true);
        navPets.setAlignmentX(Component.LEFT_ALIGNMENT);
        navLogs.setAlignmentX(Component.LEFT_ALIGNMENT);
        navWeb.setAlignmentX(Component.LEFT_ALIGNMENT);

        navPets.addActionListener(e -> switchView("PETS"));
        navLogs.addActionListener(e -> switchView("LOGS"));
        navWeb.addActionListener(e -> openWebPortalInBrowser());

        top.add(navPets);
        top.add(Box.createVerticalStrut(6));
        top.add(navLogs);
        top.add(Box.createVerticalStrut(6));
        top.add(navWeb);

        // Bottom Account Actions
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        JLabel accHeading = new JLabel("ACCOUNT & TOOLS");
        accHeading.setFont(ModernUI.FONT_SMALL_B);
        accHeading.setForeground(new Color(100, 116, 139));
        accHeading.setBorder(new EmptyBorder(0, 12, 8, 0));
        accHeading.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.NavButton btnExport = new ModernUI.NavButton("  Export CSV Report");
        ModernUI.NavButton btnPwd    = new ModernUI.NavButton("  Change Password");
        ModernUI.NavButton btnLogout = new ModernUI.NavButton("  Logout / Switch Role");
        btnExport.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnPwd.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnLogout.setAlignmentX(Component.LEFT_ALIGNMENT);

        btnExport.addActionListener(e -> handleExportReport());
        btnPwd.addActionListener(e -> handleChangePassword());
        btnLogout.addActionListener(e -> {
            appendPersistentLog("[AUTH] " + currentUser.getName() + " (" + currentUser.getRole() + ") logged out.");
            showAuthWindow();
        });

        bottom.add(accHeading);
        bottom.add(btnExport);
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(btnPwd);
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(btnLogout);

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildTopHeader() {
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel titleCol = new JPanel();
        titleCol.setOpaque(false);
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        pageTitleLabel = new JLabel("Pet Adoption Directory");
        pageTitleLabel.setFont(ModernUI.FONT_TITLE);
        pageTitleLabel.setForeground(ModernUI.TEXT_PRIMARY);
        pageSubtitleLabel = new JLabel("Real-time overview synchronized with Jakarta Servlet endpoints");
        pageSubtitleLabel.setFont(ModernUI.FONT_SUBTITLE);
        pageSubtitleLabel.setForeground(ModernUI.TEXT_SECONDARY);
        titleCol.add(pageTitleLabel);
        titleCol.add(Box.createVerticalStrut(2));
        titleCol.add(pageSubtitleLabel);

        JPanel rightCol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightCol.setOpaque(false);

        toastLabel = new JLabel("");
        toastLabel.setFont(ModernUI.FONT_SMALL_B);
        toastLabel.setOpaque(true);
        toastLabel.setBorder(new EmptyBorder(6, 12, 6, 12));
        toastLabel.setVisible(false);
        rightCol.add(toastLabel);

        ModernUI.PillLabel storageBadge = new ModernUI.PillLabel(
                DatabaseConnection.getStorageModeLabel(), ModernUI.PRIMARY_SOFT, ModernUI.PRIMARY);
        rightCol.add(storageBadge);

        ModernUI.ModernButton btnSync = ModernUI.outline("Refresh / Sync");
        btnSync.addActionListener(e -> {
            refreshTableData();
            loadExistingLogs();
            showToast("Synced latest records", false);
        });
        rightCol.add(btnSync);

        if (currentUser instanceof Shelter) {
            ModernUI.ModernButton btnQuickAdd = ModernUI.primary("+ List New Pet");
            btnQuickAdd.addActionListener(e -> handleListPet((Shelter) currentUser));
            rightCol.add(btnQuickAdd);
        }

        topBar.add(titleCol, BorderLayout.WEST);
        topBar.add(rightCol, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildPetsView() {
        JPanel container = new JPanel(new BorderLayout(0, 16));
        container.setOpaque(false);

        // --- KPI METRICS + DISTRIBUTION BAR ---
        JPanel metricsSection = new JPanel(new BorderLayout(0, 12));
        metricsSection.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        kpiGrid.setOpaque(false);
        cardTotal = new ModernUI.StatCard("Total Pets", "In adoption registry", ModernUI.PRIMARY);
        cardAvail = new ModernUI.StatCard("Available", "Ready for applications", ModernUI.SUCCESS);
        cardPend  = new ModernUI.StatCard("Pending", "Awaiting admin review", ModernUI.WARNING);
        cardAdopt = new ModernUI.StatCard("Adopted", "Successfully placed", ModernUI.INFO);
        kpiGrid.add(cardTotal);
        kpiGrid.add(cardAvail);
        kpiGrid.add(cardPend);
        kpiGrid.add(cardAdopt);

        ModernUI.RoundedPanel ratioCard = new ModernUI.RoundedPanel(12);
        ratioCard.setLayout(new BorderLayout(16, 0));
        ratioCard.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel ratioTitle = new JLabel("Adoption Pipeline Distribution");
        ratioTitle.setFont(ModernUI.FONT_SMALL_B);
        ratioTitle.setForeground(ModernUI.TEXT_SECONDARY);
        ratioBar = new ModernUI.AdoptionRatioBar();
        ratioTextLabel = new JLabel("0% Adopted");
        ratioTextLabel.setFont(ModernUI.FONT_SMALL_B);
        ratioTextLabel.setForeground(ModernUI.PRIMARY);
        ratioCard.add(ratioTitle, BorderLayout.WEST);
        ratioCard.add(ratioBar, BorderLayout.CENTER);
        ratioCard.add(ratioTextLabel, BorderLayout.EAST);

        metricsSection.add(kpiGrid, BorderLayout.CENTER);
        metricsSection.add(ratioCard, BorderLayout.SOUTH);

        // --- MAIN DIRECTORY CARD ---
        ModernUI.RoundedPanel tableCard = new ModernUI.RoundedPanel(16);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(16, 18, 14, 18));

        // Toolbar: Live Search + Status Filter Pills
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        searchField = new ModernUI.ModernTextField("Search by pet ID, name, species, or applicant...", 26);
        searchField.setPreferredSize(new Dimension(310, 38));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { refreshTableData(); }
            @Override public void removeUpdate(DocumentEvent e)  { refreshTableData(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshTableData(); }
        });

        JPanel filterPills = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        filterPills.setOpaque(false);
        btnFilterAll   = makeFilterPill("All", "ALL");
        btnFilterAvail = makeFilterPill("Available", Pet.STATUS_AVAILABLE);
        btnFilterPend  = makeFilterPill("Pending", Pet.STATUS_PENDING);
        btnFilterAdopt = makeFilterPill("Adopted", Pet.STATUS_ADOPTED);
        filterPills.add(btnFilterAll);
        filterPills.add(btnFilterAvail);
        filterPills.add(btnFilterPend);
        filterPills.add(btnFilterAdopt);
        updateFilterPillStyles();

        toolbar.add(searchField, BorderLayout.WEST);
        toolbar.add(filterPills, BorderLayout.EAST);

        // Modern Styled Table
        String[] columns = {"ID", "PET NAME", "SPECIES", "STATUS", "APPLICANT"};
        tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        petTable = new JTable(tableModel);
        petTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ModernUI.styleTable(petTable);
        petTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        petTable.getColumnModel().getColumn(1).setPreferredWidth(160);
        petTable.getColumnModel().getColumn(2).setPreferredWidth(140);
        petTable.getColumnModel().getColumn(3).setPreferredWidth(130);
        petTable.getColumnModel().getColumn(4).setPreferredWidth(220);

        JScrollPane tableScroll = new JScrollPane(petTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER_SUBTLE));
        tableScroll.getViewport().setBackground(Color.WHITE);

        // Role-Based Action Footer
        JPanel actionFooter = new JPanel(new BorderLayout());
        actionFooter.setOpaque(false);
        actionFooter.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel roleButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        roleButtons.setOpaque(false);

        if (currentUser instanceof Shelter) {
            ModernUI.ModernButton btnAdd = ModernUI.primary("+ List New Pet");
            ModernUI.ModernButton btnEdit = ModernUI.outline("Edit Pet");
            ModernUI.ModernButton btnDel = ModernUI.danger("Remove Available");
            btnAdd.addActionListener(e -> handleListPet((Shelter) currentUser));
            btnEdit.addActionListener(e -> handleEditPet((Shelter) currentUser));
            btnDel.addActionListener(e -> handleDeletePet((Shelter) currentUser));
            roleButtons.add(btnAdd);
            roleButtons.add(btnEdit);
            roleButtons.add(btnDel);
        } else if (currentUser instanceof Adopter) {
            ModernUI.ModernButton btnApply = ModernUI.primary("Apply for Adoption");
            ModernUI.ModernButton btnWithdraw = ModernUI.warning("Withdraw My Application");
            btnApply.addActionListener(e -> handleApplyForPet((Adopter) currentUser));
            btnWithdraw.addActionListener(e -> handleWithdrawApplication((Adopter) currentUser));
            roleButtons.add(btnApply);
            roleButtons.add(btnWithdraw);
        } else if (currentUser instanceof Admin) {
            ModernUI.ModernButton btnApprove = ModernUI.success("Approve Adoption");
            ModernUI.ModernButton btnReject = ModernUI.danger("Reject Application");
            btnApprove.addActionListener(e -> handleApprovePet((Admin) currentUser));
            btnReject.addActionListener(e -> handleRejectPet((Admin) currentUser));
            roleButtons.add(btnApprove);
            roleButtons.add(btnReject);
        }

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);
        ModernUI.ModernButton btnNotify = ModernUI.subtle("Send Notification Thread");
        btnNotify.addActionListener(e -> handleSendNotification());
        rightActions.add(btnNotify);

        actionFooter.add(roleButtons, BorderLayout.WEST);
        actionFooter.add(rightActions, BorderLayout.EAST);

        tableCard.add(toolbar, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        tableCard.add(actionFooter, BorderLayout.SOUTH);

        container.add(metricsSection, BorderLayout.NORTH);
        container.add(tableCard, BorderLayout.CENTER);
        return container;
    }

    private JPanel buildLogsView() {
        ModernUI.RoundedPanel card = new ModernUI.RoundedPanel(16);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);
        JLabel hdr = new JLabel("System & Servlet Audit Trail");
        hdr.setFont(ModernUI.FONT_H2);
        hdr.setForeground(ModernUI.TEXT_PRIMARY);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        logSearchField = new ModernUI.ModernTextField("Filter logs (e.g. ADMIN, SERVLET, AUTH)...", 24);
        logSearchField.setPreferredSize(new Dimension(260, 36));
        logSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { loadExistingLogs(); }
            @Override public void removeUpdate(DocumentEvent e)  { loadExistingLogs(); }
            @Override public void changedUpdate(DocumentEvent e) { loadExistingLogs(); }
        });
        ModernUI.ModernButton btnReload = ModernUI.outline("Reload Logs");
        btnReload.addActionListener(e -> loadExistingLogs());
        controls.add(logSearchField);
        controls.add(btnReload);

        top.add(hdr, BorderLayout.WEST);
        top.add(controls, BorderLayout.EAST);

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setFont(ModernUI.FONT_MONO);
        logArea.setBackground(new Color(15, 23, 42));
        logArea.setForeground(new Color(226, 232, 240));
        logArea.setBorder(new EmptyBorder(14, 16, 14, 16));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(30, 41, 59)));

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void switchView(String name) {
        contentCards.show(contentPanel, name);
        navPets.setActive("PETS".equals(name));
        navLogs.setActive("LOGS".equals(name));
        if ("PETS".equals(name)) {
            pageTitleLabel.setText("Pet Adoption Directory");
            pageSubtitleLabel.setText("Real-time overview synchronized with Jakarta Servlet endpoints");
            refreshTableData();
        } else {
            pageTitleLabel.setText("Activity Audit Log");
            pageSubtitleLabel.setText("Persistent timestamped ledger of desktop and web portal events");
            loadExistingLogs();
        }
    }

    private ModernUI.ModernButton makeFilterPill(String label, String filterVal) {
        ModernUI.ModernButton btn = ModernUI.outline(label);
        btn.setFont(ModernUI.FONT_SMALL_B);
        btn.setRadius(18);
        btn.setBorder(new EmptyBorder(6, 14, 6, 14));
        btn.addActionListener(e -> {
            activeStatusFilter = filterVal;
            updateFilterPillStyles();
            refreshTableData();
        });
        return btn;
    }

    private void updateFilterPillStyles() {
        applyPillState(btnFilterAll,   "ALL".equals(activeStatusFilter));
        applyPillState(btnFilterAvail, Pet.STATUS_AVAILABLE.equals(activeStatusFilter));
        applyPillState(btnFilterPend,  Pet.STATUS_PENDING.equals(activeStatusFilter));
        applyPillState(btnFilterAdopt, Pet.STATUS_ADOPTED.equals(activeStatusFilter));
    }

    private void applyPillState(ModernUI.ModernButton btn, boolean active) {
        if (active) {
            btn.setColors(ModernUI.PRIMARY, ModernUI.PRIMARY_HOVER, Color.WHITE, null);
        } else {
            btn.setColors(Color.WHITE, new Color(241, 245, 249), ModernUI.TEXT_SECONDARY, ModernUI.BORDER_SUBTLE);
        }
    }

    private void showToast(String message, boolean isError) {
        if (toastLabel == null) return;
        toastLabel.setText(message);
        toastLabel.setBackground(isError ? ModernUI.DANGER_BG : ModernUI.SUCCESS_BG);
        toastLabel.setForeground(isError ? ModernUI.DANGER_HOVER : ModernUI.SUCCESS_DARK);
        toastLabel.setVisible(true);
        if (toastTimer != null && toastTimer.isRunning()) {
            toastTimer.stop();
        }
        toastTimer = new Timer(4000, e -> toastLabel.setVisible(false));
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    // =========================================================================
    // 3. CUSTOM STYLED MODAL DIALOGS & ROLE ACTIONS
    // =========================================================================
    private void handleListPet(Shelter shelter) {
        JDialog dialog = createStyledDialog("List New Pet for Adoption", 420, 360);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel errLbl = new JLabel(" ");
        errLbl.setFont(ModernUI.FONT_SMALL_B);
        errLbl.setOpaque(true);
        errLbl.setBorder(new EmptyBorder(6, 10, 6, 10));
        errLbl.setVisible(false);
        errLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernTextField idField = new ModernUI.ModernTextField("e.g. 103", 16);
        ModernUI.ModernTextField nameField = new ModernUI.ModernTextField("e.g. Bruno", 16);
        ModernUI.ModernTextField speciesField = new ModernUI.ModernTextField("e.g. Golden Retriever", 16);
        idField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        speciesField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        idField.setAlignmentX(Component.LEFT_ALIGNMENT);
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        speciesField.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(errLbl);
        body.add(Box.createVerticalStrut(6));
        body.add(makeFieldLabel("Pet ID (positive whole number)"));
        body.add(Box.createVerticalStrut(4));
        body.add(idField);
        body.add(Box.createVerticalStrut(12));
        body.add(makeFieldLabel("Pet Name"));
        body.add(Box.createVerticalStrut(4));
        body.add(nameField);
        body.add(Box.createVerticalStrut(12));
        body.add(makeFieldLabel("Species / Breed"));
        body.add(Box.createVerticalStrut(4));
        body.add(speciesField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        ModernUI.ModernButton btnCancel = ModernUI.outline("Cancel");
        ModernUI.ModernButton btnSave = ModernUI.primary("Save Pet Listing");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnSave.addActionListener(e -> {
            String idStr = idField.getText().trim();
            String name = nameField.getText().trim();
            String species = speciesField.getText().trim();
            int id;
            try { id = Integer.parseInt(idStr); }
            catch (NumberFormatException ex) { showInlineAlert(errLbl, "Pet ID must be a valid whole number.", true); return; }
            if (id <= 0) { showInlineAlert(errLbl, "Pet ID must be greater than 0.", true); return; }
            if (petDAO.existsById(id)) { showInlineAlert(errLbl, "Pet ID #" + id + " already exists.", true); return; }
            if (name.length() < 2 || name.length() > 50) { showInlineAlert(errLbl, "Pet name must be 2–50 characters.", true); return; }
            if (!species.matches("[a-zA-Z\\s-]{2,40}")) { showInlineAlert(errLbl, "Species must be 2–40 letters.", true); return; }

            Pet newPet = new Pet(id, name, species, Pet.STATUS_AVAILABLE);
            petDAO.add(newPet);
            shelter.listPet(newPet);
            refreshTableData();
            appendPersistentLog("[SHELTER] " + shelter.getName() + " listed pet #" + id + " (" + name + " - " + species + ") [Available]");
            showToast("Listed " + name + " (#" + id + ") successfully!", false);
            dialog.dispose();
        });
        footer.add(btnCancel);
        footer.add(btnSave);

        JPanel root = (JPanel) dialog.getContentPane();
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void handleEditPet(Shelter shelter) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select a pet row first to edit.", true); return; }

        JDialog dialog = createStyledDialog("Edit Pet #" + selected.getId(), 400, 300);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel errLbl = new JLabel(" ");
        errLbl.setFont(ModernUI.FONT_SMALL_B);
        errLbl.setOpaque(true);
        errLbl.setBorder(new EmptyBorder(6, 10, 6, 10));
        errLbl.setVisible(false);
        errLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernTextField nameField = new ModernUI.ModernTextField("Pet Name", 16);
        nameField.setText(selected.getName());
        ModernUI.ModernTextField speciesField = new ModernUI.ModernTextField("Species", 16);
        speciesField.setText(selected.getType());
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        speciesField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        nameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        speciesField.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(errLbl);
        body.add(Box.createVerticalStrut(6));
        body.add(makeFieldLabel("Pet Name"));
        body.add(Box.createVerticalStrut(4));
        body.add(nameField);
        body.add(Box.createVerticalStrut(12));
        body.add(makeFieldLabel("Species / Breed"));
        body.add(Box.createVerticalStrut(4));
        body.add(speciesField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        ModernUI.ModernButton btnCancel = ModernUI.outline("Cancel");
        ModernUI.ModernButton btnSave = ModernUI.primary("Update Pet");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnSave.addActionListener(e -> {
            String name = nameField.getText().trim();
            String species = speciesField.getText().trim();
            if (name.length() < 2 || name.length() > 50 || !species.matches("[a-zA-Z\\s-]{2,40}")) {
                showInlineAlert(errLbl, "Enter valid name (2–50 chars) & species (letters only).", true);
                return;
            }
            selected.setName(name);
            selected.setType(species);
            petDAO.update(selected);
            refreshTableData();
            appendPersistentLog("[SHELTER] " + shelter.getName() + " updated pet #" + selected.getId() + " (" + name + " - " + species + ")");
            showToast("Updated pet #" + selected.getId(), false);
            dialog.dispose();
        });
        footer.add(btnCancel);
        footer.add(btnSave);

        JPanel root = (JPanel) dialog.getContentPane();
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void handleChangePassword() {
        JDialog dialog = createStyledDialog("Change Account Password", 420, 355);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel errLbl = new JLabel(" ");
        errLbl.setFont(ModernUI.FONT_SMALL_B);
        errLbl.setOpaque(true);
        errLbl.setBorder(new EmptyBorder(6, 10, 6, 10));
        errLbl.setVisible(false);
        errLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernUI.ModernPasswordField curField = new ModernUI.ModernPasswordField("Current password", 16);
        ModernUI.ModernPasswordField newField = new ModernUI.ModernPasswordField("New password (min 6 chars)", 16);
        ModernUI.ModernPasswordField cnfField = new ModernUI.ModernPasswordField("Confirm new password", 16);
        curField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        newField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cnfField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        curField.setAlignmentX(Component.LEFT_ALIGNMENT);
        newField.setAlignmentX(Component.LEFT_ALIGNMENT);
        cnfField.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(errLbl);
        body.add(Box.createVerticalStrut(6));
        body.add(makeFieldLabel("Current Password"));
        body.add(Box.createVerticalStrut(4));
        body.add(curField);
        body.add(Box.createVerticalStrut(12));
        body.add(makeFieldLabel("New Password"));
        body.add(Box.createVerticalStrut(4));
        body.add(newField);
        body.add(Box.createVerticalStrut(12));
        body.add(makeFieldLabel("Confirm New Password"));
        body.add(Box.createVerticalStrut(4));
        body.add(cnfField);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        ModernUI.ModernButton btnCancel = ModernUI.outline("Cancel");
        ModernUI.ModernButton btnSave = ModernUI.success("Update Password");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnSave.addActionListener(e -> {
            String np = new String(newField.getPassword());
            if (!np.equals(new String(cnfField.getPassword()))) {
                showInlineAlert(errLbl, "New passwords do not match.", true);
                return;
            }
            try {
                userDAO.changePassword(currentUser.getEmail(), new String(curField.getPassword()), np);
                appendPersistentLog("[AUTH] " + currentUser.getEmail() + " updated account password.");
                showToast("Password updated securely!", false);
                dialog.dispose();
            } catch (IllegalArgumentException ex) {
                showInlineAlert(errLbl, ex.getMessage(), true);
            }
        });
        footer.add(btnCancel);
        footer.add(btnSave);

        JPanel root = (JPanel) dialog.getContentPane();
        root.add(body, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JDialog createStyledDialog(String title, int width, int height) {
        JDialog dialog = new JDialog(mainFrame, title, true);
        dialog.setSize(width, height);
        dialog.setLocationRelativeTo(mainFrame);
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel hdr = new JLabel(title);
        hdr.setFont(ModernUI.FONT_H2);
        hdr.setForeground(ModernUI.TEXT_PRIMARY);
        root.add(hdr, BorderLayout.NORTH);
        dialog.setContentPane(root);
        return dialog;
    }

    private void handleDeletePet(Shelter shelter) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select a pet row to remove.", true); return; }
        if (!Pet.STATUS_AVAILABLE.equalsIgnoreCase(selected.getStatus())) {
            showToast("Only Available pets can be removed.", true);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(mainFrame,
                "Remove pet #" + selected.getId() + " (" + selected.getName() + ")?",
                "Confirm Removal", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            petDAO.delete(selected.getId());
            refreshTableData();
            appendPersistentLog("[SHELTER] " + shelter.getName() + " removed pet #" + selected.getId() + " (" + selected.getName() + ")");
            showToast("Removed pet #" + selected.getId(), false);
        }
    }

    private void handleApplyForPet(Adopter adopter) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select an Available pet first.", true); return; }
        if (!Pet.STATUS_AVAILABLE.equalsIgnoreCase(selected.getStatus())) {
            showToast(selected.getName() + " is currently " + selected.getStatus() + ".", true);
            return;
        }
        if (adopter.applyForPet(selected)) {
            petDAO.update(selected);
            refreshTableData();
            appendPersistentLog("[ADOPTER] " + adopter.getName() + " applied for pet #" + selected.getId()
                    + " (" + selected.getName() + ") -> Status: Pending");
            showToast("Applied for " + selected.getName() + "! Status is now Pending.", false);
        }
    }

    private void handleWithdrawApplication(Adopter adopter) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select your Pending application to withdraw.", true); return; }
        if (!Pet.STATUS_PENDING.equalsIgnoreCase(selected.getStatus())
                || !adopter.getEmail().equalsIgnoreCase(selected.getApplicantEmail())) {
            showToast("You can only withdraw your own Pending applications.", true);
            return;
        }
        selected.setStatus(Pet.STATUS_AVAILABLE);
        selected.setApplicantEmail("");
        petDAO.update(selected);
        refreshTableData();
        appendPersistentLog("[ADOPTER] " + adopter.getName() + " withdrew application for pet #" + selected.getId()
                + " (" + selected.getName() + ") -> Status: Available");
        showToast("Application withdrawn. " + selected.getName() + " is Available again.", false);
    }

    private void handleApprovePet(Admin admin) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select a Pending pet application to approve.", true); return; }
        if (!Pet.STATUS_PENDING.equalsIgnoreCase(selected.getStatus())) {
            showToast("Only Pending applications can be approved.", true);
            return;
        }
        if (admin.approvePet(selected)) {
            petDAO.update(selected);
            refreshTableData();
            appendPersistentLog("[ADMIN] " + admin.getName() + " approved adoption for pet #" + selected.getId()
                    + " (" + selected.getName() + ", Applicant: " + selected.getApplicantEmail() + ") -> Status: Adopted");
            showToast("Approved adoption for " + selected.getName() + "!", false);
        }
    }

    private void handleRejectPet(Admin admin) {
        Pet selected = getSelectedPet();
        if (selected == null) { showToast("Select a Pending pet application to reject.", true); return; }
        if (!Pet.STATUS_PENDING.equalsIgnoreCase(selected.getStatus())) {
            showToast("Only Pending applications can be rejected.", true);
            return;
        }
        String prev = selected.getApplicantEmail();
        if (admin.rejectPet(selected)) {
            petDAO.update(selected);
            refreshTableData();
            appendPersistentLog("[ADMIN] " + admin.getName() + " rejected application (" + prev + ") for pet #"
                    + selected.getId() + " (" + selected.getName() + ") -> Status: Available");
            showToast("Rejected application. " + selected.getName() + " is Available again.", false);
        }
    }

    private void handleSendNotification() {
        String customMsg = "Adoption Update from " + currentUser.getName() + " (" + currentUser.getRole() + ")";
        appendPersistentLog("[THREAD] Notification task started by " + currentUser.getName() + "...");
        showToast("Sending background notification...", false);
        NotificationThread t = new NotificationThread(customMsg, statusMsg ->
                SwingUtilities.invokeLater(() -> {
                    if (logArea != null) {
                        logArea.append(statusMsg + "\n");
                        logArea.setCaretPosition(logArea.getDocument().getLength());
                    }
                    if (statusMsg.contains("Sent successfully")) {
                        activityLogDAO.append("[THREAD] " + statusMsg);
                        showToast("Background notification sent!", false);
                    }
                })
        );
        t.start();
    }

    private void openWebPortalInBrowser() {
        if (!webBridgeServer.isRunning()) {
            showToast("Embedded Web Portal is not running.", true);
            return;
        }
        String url = "http://localhost:" + webBridgeServer.getPort();
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(java.net.URI.create(url));
                showToast("Opened Servlet Web Portal at " + url, false);
            } else {
                JOptionPane.showMessageDialog(mainFrame, "Open in browser:\n" + url);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(mainFrame, "Open in browser:\n" + url);
        }
    }

    private void handleExportReport() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("pet-adoption-report.csv"));
        if (chooser.showSaveDialog(mainFrame) != JFileChooser.APPROVE_OPTION) return;
        File outFile = chooser.getSelectedFile();
        try (BufferedWriter writer = Files.newBufferedWriter(outFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write("ID,Pet Name,Species,Status,Applicant Email");
            writer.newLine();
            for (Pet p : petDAO.getAllPets()) {
                writer.write(p.getId() + "," + p.getName() + "," + p.getType() + ","
                        + p.getStatus() + "," + p.getApplicantEmail());
                writer.newLine();
            }
            appendPersistentLog("[REPORT] Exported adoption report to " + outFile.getName());
            showToast("Exported report to " + outFile.getName(), false);
        } catch (IOException ex) {
            showToast("Export failed: " + ex.getMessage(), true);
        }
    }

    private Pet getSelectedPet() {
        int row = petTable.getSelectedRow();
        if (row < 0) return null;
        Object idVal = tableModel.getValueAt(row, 0);
        return (idVal instanceof Integer) ? petDAO.getById((Integer) idVal) : null;
    }

    private void refreshTableData() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        String query = (searchField != null) ? searchField.getText() : "";
        for (Pet p : petDAO.searchPets(query, activeStatusFilter)) {
            String applicant = (p.getApplicantEmail() == null || p.getApplicantEmail().isEmpty()) ? "—" : p.getApplicantEmail();
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getType(), p.getStatus(), applicant});
        }

        List<Pet> all = petDAO.getAllPets();
        long avail = all.stream().filter(p -> Pet.STATUS_AVAILABLE.equalsIgnoreCase(p.getStatus())).count();
        long pend  = all.stream().filter(p -> Pet.STATUS_PENDING.equalsIgnoreCase(p.getStatus())).count();
        long adopt = all.stream().filter(p -> Pet.STATUS_ADOPTED.equalsIgnoreCase(p.getStatus())).count();

        if (cardTotal != null) {
            cardTotal.setValue(all.size());
            cardAvail.setValue(avail);
            cardPend.setValue(pend);
            cardAdopt.setValue(adopt);
        }
        if (ratioBar != null) {
            ratioBar.setCounts(avail, pend, adopt);
            int pct = all.isEmpty() ? 0 : (int) Math.round((adopt * 100.0) / all.size());
            ratioTextLabel.setText(pct + "% Adopted  •  " + avail + " Open");
        }
    }

    private void loadExistingLogs() {
        if (logArea == null) return;
        String filter = (logSearchField != null) ? logSearchField.getText().trim().toLowerCase() : "";
        logArea.setText("");
        List<String> history = activityLogDAO.loadAll();
        if (history.isEmpty()) {
            logArea.append("Activity audit log initialized.\n");
        } else {
            for (String line : history) {
                if (filter.isEmpty() || line.toLowerCase().contains(filter)) {
                    logArea.append(line + "\n");
                }
            }
        }
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void appendPersistentLog(String message) {
        String formatted = activityLogDAO.append(message);
        if (logArea != null) {
            String filter = (logSearchField != null) ? logSearchField.getText().trim().toLowerCase() : "";
            if (filter.isEmpty() || formatted.toLowerCase().contains(filter)) {
                logArea.append(formatted + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }
        }
    }

    private static String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "U";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(petAdoption::new);
    }
}
=======
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import core.*;
import database.PetDAO;
import database.UserDAO;

public class petAdoption {
    private PetDAO petDAO;
    private UserDAO userDAO;
    private JTable petTable;
    private DefaultTableModel tableModel;
    private JTextArea logArea;

    public petAdoption() {
        // Initialize DAOs (Now working with ArrayLists)
        petDAO = new PetDAO();
        userDAO = new UserDAO();

        // Initialize our Users (Role-Based)
        User adopter = new Adopter("Rahul", "rahul@example.com");
        User shelter = new Shelter("Happy Paws", "shelter@gmail.com");
        User admin = new Admin("System Admin", "admin@pet.com");

        // Seed some initial data
        petDAO.add(new Pet(101, "Tommy", "Dog", "Available"));
        petDAO.add(new Pet(102, "Milo", "Cat", "Available"));

        createAndShowGUI(adopter, shelter, admin);
    }

    private void createAndShowGUI(User adopter, User shelter, User admin) {
        JFrame frame = new JFrame("Pet Adoption System (In-Memory)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 550);
        frame.setLayout(new BorderLayout(10, 10));

        // --- 1. PET TABLE (Center) ---
        String[] columns = {"ID", "Pet Name", "Species", "Status"};
        tableModel = new DefaultTableModel(columns, 0);
        petTable = new JTable(tableModel);
        refreshTableData();

        // --- 2. LOG AREA (East) ---
        logArea = new JTextArea(10, 35);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setBackground(new Color(245, 245, 245));
        logArea.setBorder(BorderFactory.createTitledBorder("Activity Log"));
        logArea.append("System started in Offline Mode...\n");

        // --- 3. BUTTON PANEL (South) ---
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        JButton btnAdd = new JButton("Shelter: List Pet");
        JButton btnApply = new JButton("Adopter: Apply");
        JButton btnApprove = new JButton("Admin: Approve");
        JButton btnThread = new JButton("Send Notification");

        btnPanel.add(btnAdd);
        btnPanel.add(btnApply);
        btnPanel.add(btnApprove);
        btnPanel.add(btnThread);

        // --- BUTTON LOGIC ---

        // SHELTER ACTION
        btnAdd.addActionListener(e -> {
            String idStr = JOptionPane.showInputDialog("Enter Pet ID:");
            String name = JOptionPane.showInputDialog("Enter Pet Name:");
            String type = JOptionPane.showInputDialog("Enter Species:");
            if (idStr != null && name != null) {
                Pet newPet = new Pet(Integer.parseInt(idStr), name, type, "Available");
                petDAO.add(newPet);
                ((Shelter) shelter).listPet(newPet); // Call core logic
                refreshTableData();
                logArea.append("[SHELTER] " + shelter.getName() + " listed " + name + "\n");
            }
        });

        // ADOPTER ACTION
        btnApply.addActionListener(e -> {
            int row = petTable.getSelectedRow();
            if (row != -1) {
                Pet p = petDAO.getById((int) tableModel.getValueAt(row, 0));
                ((Adopter) adopter).applyForPet(p); // Call core logic
                logArea.append("[ADOPTER] " + adopter.getName() + " applied for " + p.getName() + "\n");
            } else {
                JOptionPane.showMessageDialog(frame, "Select a pet first!");
            }
        });

        // ADMIN ACTION
        btnApprove.addActionListener(e -> {
            int row = petTable.getSelectedRow();
            if (row != -1) {
                Pet p = petDAO.getById((int) tableModel.getValueAt(row, 0));
                ((Admin) admin).approvePet(p); // Call core logic
                logArea.append("[ADMIN] " + admin.getName() + " approved " + p.getName() + "\n");
            } else {
                JOptionPane.showMessageDialog(frame, "Select a pet to approve!");
            }
        });

        // THREAD ACTION
        btnThread.addActionListener(e -> {
            NotificationThread t = new NotificationThread("Adoption Process Update");
            t.start(); // Start background thread
            logArea.append("[THREAD] Notification process started in background...\n");
        });

        // ASSEMBLY
        frame.add(new JScrollPane(petTable), BorderLayout.CENTER);
        frame.add(new JScrollPane(logArea), BorderLayout.EAST);
        frame.add(btnPanel, BorderLayout.SOUTH);

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void refreshTableData() {
        tableModel.setRowCount(0);
        for (Pet p : petDAO.getAllPets()) {
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getType(), p.getStatus()});
        }
    }

    public static void main(String[] args) {
        // Use a modern UI look
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        new petAdoption();
    }
}
>>>>>>> 7759058274adae02bdd2df73c63492ad860ed929
