package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Pure Java2D modern Swing UI design system (zero external dependencies).
 * Provides antialiased rounded cards, buttons with hover states, focus-ring inputs,
 * pill badges, KPI stat cards, sidebar navigation buttons, and distribution bar charts.
 */
public final class ModernUI {

    // --- Color Palette (Slate + Indigo + Semantic Accents) ---
    public static final Color BG_CANVAS      = new Color(248, 250, 252); // #F8FAFC
    public static final Color BG_CARD        = Color.WHITE;
    public static final Color BG_SIDEBAR     = new Color(15, 23, 42);    // #0F172A
    public static final Color BG_SIDEBAR_HOV = new Color(30, 41, 59);    // #1E293B
    public static final Color BG_SIDEBAR_ACT = new Color(51, 65, 85);    // #334155
    public static final Color BORDER_SUBTLE  = new Color(226, 232, 240); // #E2E8F0
    public static final Color BORDER_FOCUS   = new Color(79, 70, 229);   // #4F46E5

    public static final Color TEXT_PRIMARY   = new Color(15, 23, 42);    // #0F172A
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139); // #64748B
    public static final Color TEXT_ON_DARK   = new Color(241, 245, 249); // #F1F5F9
    public static final Color TEXT_MUTED_DK  = new Color(148, 163, 184); // #94A3B8

    public static final Color PRIMARY        = new Color(79, 70, 229);   // #4F46E5
    public static final Color PRIMARY_HOVER  = new Color(67, 56, 202);   // #4338CA
    public static final Color PRIMARY_SOFT   = new Color(238, 242, 255); // #EEF2FF

    public static final Color SUCCESS        = new Color(16, 185, 129);  // #10B981
    public static final Color SUCCESS_DARK   = new Color(4, 120, 87);    // #047857
    public static final Color SUCCESS_BG     = new Color(209, 250, 229); // #D1FAE5

    public static final Color WARNING        = new Color(245, 158, 11);  // #F59E0B
    public static final Color WARNING_DARK   = new Color(180, 83, 9);    // #B45309
    public static final Color WARNING_BG     = new Color(254, 243, 199); // #FEF3C7

    public static final Color INFO           = new Color(37, 99, 235);   // #2563EB
    public static final Color INFO_DARK      = new Color(29, 78, 216);   // #1D4ED8
    public static final Color INFO_BG        = new Color(219, 234, 254); // #DBEAFE

    public static final Color DANGER         = new Color(239, 68, 68);   // #EF4444
    public static final Color DANGER_HOVER   = new Color(220, 38, 38);   // #DC2626
    public static final Color DANGER_BG      = new Color(254, 226, 226); // #FEE2E2

    // --- Typography ---
    public static final String FONT_FAMILY = resolveFontFamily();
    public static final Font FONT_TITLE    = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_H2       = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_H3       = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY     = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BOLD     = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL    = new Font(FONT_FAMILY, Font.PLAIN, 11);
    public static final Font FONT_SMALL_B  = new Font(FONT_FAMILY, Font.BOLD, 11);
    public static final Font FONT_MONO     = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private ModernUI() {}

    public static ModernButton primary(String text) { return ModernButton.primary(text); }
    public static ModernButton success(String text) { return ModernButton.success(text); }
    public static ModernButton danger(String text)  { return ModernButton.danger(text); }
    public static ModernButton warning(String text) { return ModernButton.warning(text); }
    public static ModernButton outline(String text) { return ModernButton.outline(text); }
    public static ModernButton subtle(String text)  { return ModernButton.subtle(text); }


    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Display", "Roboto", "SansSerif"};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String p : preferred) {
            for (String a : available) {
                if (a.equalsIgnoreCase(p)) {
                    return a;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    public static void enableAA(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * Rounded card panel with crisp 1px border and subtle drop depth.
     */
    public static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public RoundedPanel(int radius) {
            this(radius, BG_CARD, BORDER_SUBTLE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, w - 1, h - 1, radius, radius));
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 2, h - 2, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Gradient Hero Panel for the Login Screen branding side.
     */
    public static class GradientPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color topColor;
        private final Color bottomColor;

        public GradientPanel(Color topColor, Color bottomColor) {
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            GradientPaint gp = new GradientPaint(0, 0, topColor, getWidth(), getHeight(), bottomColor);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Subtle decorative translucent circles
            g2.setColor(new Color(255, 255, 255, 16));
            g2.fillOval(-60, getHeight() - 180, 260, 260);
            g2.fillOval(getWidth() - 120, -60, 210, 210);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Custom Vector Paw Emblem component.
     */
    public static class PawEmblem extends JComponent {
        private static final long serialVersionUID = 1L;
        private final int size;
        private final Color bg;
        private final Color fg;

        public PawEmblem(int size, Color bg, Color fg) {
            this.size = size;
            this.bg = bg;
            this.fg = fg;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, size, size, size * 0.32, size * 0.32));

            g2.setColor(fg);
            double s = size / 40.0;
            // Main pad
            g2.fill(new Ellipse2D.Double(12 * s, 19 * s, 16 * s, 13 * s));
            // 4 toe pads
            g2.fill(new Ellipse2D.Double(8 * s, 13 * s, 6 * s, 7.5 * s));
            g2.fill(new Ellipse2D.Double(14.5 * s, 9 * s, 5.5 * s, 7.5 * s));
            g2.fill(new Ellipse2D.Double(20.5 * s, 9 * s, 5.5 * s, 7.5 * s));
            g2.fill(new Ellipse2D.Double(26.5 * s, 13 * s, 6 * s, 7.5 * s));
            g2.dispose();
        }
    }

    /**
     * Modern Flat Rounded Button with smooth hover & press styling.
     */
    public static class ModernButton extends JButton {
        private static final long serialVersionUID = 1L;
        private Color baseBg;
        private Color hoverBg;
        private Color fgColor;
        private Color borderCol;
        private int radius = 10;
        private boolean hovered = false;

        public ModernButton(String text, Color baseBg, Color hoverBg, Color fgColor) {
            this(text, baseBg, hoverBg, fgColor, null);
        }

        public ModernButton(String text, Color baseBg, Color hoverBg, Color fgColor, Color borderCol) {
            super(text);
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.fgColor = fgColor;
            this.borderCol = borderCol;
            setFont(FONT_BOLD);
            setForeground(fgColor);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 16, 9, 16));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            });
        }

        public static ModernButton primary(String text) {
            return new ModernButton(text, PRIMARY, PRIMARY_HOVER, Color.WHITE);
        }

        public static ModernButton success(String text) {
            return new ModernButton(text, SUCCESS, SUCCESS_DARK, Color.WHITE);
        }

        public static ModernButton danger(String text) {
            return new ModernButton(text, DANGER, DANGER_HOVER, Color.WHITE);
        }

        public static ModernButton warning(String text) {
            return new ModernButton(text, WARNING, WARNING_DARK, Color.WHITE);
        }

        public static ModernButton outline(String text) {
            return new ModernButton(text, Color.WHITE, new Color(241, 245, 249), TEXT_PRIMARY, BORDER_SUBTLE);
        }

        public static ModernButton subtle(String text) {
            return new ModernButton(text, PRIMARY_SOFT, new Color(224, 231, 255), PRIMARY);
        }

        public void setColors(Color baseBg, Color hoverBg, Color fgColor, Color borderCol) {
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.fgColor = fgColor;
            this.borderCol = borderCol;
            setForeground(fgColor);
            repaint();
        }

        public void setRadius(int radius) {
            this.radius = radius;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            Color fill = !isEnabled() ? new Color(203, 213, 225) : (hovered ? hoverBg : baseBg);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            if (borderCol != null) {
                g2.setColor(borderCol);
                g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, radius, radius));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Sidebar navigation item with active highlight indicator.
     */
    public static class NavButton extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean active = false;
        private boolean hovered = false;

        public NavButton(String text) {
            super(text);
            setFont(FONT_BOLD);
            setForeground(TEXT_MUTED_DK);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(11, 16, 11, 16));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            });
        }

        public void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Color.WHITE : TEXT_MUTED_DK);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            if (active) {
                g2.setColor(PRIMARY);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            } else if (hovered) {
                g2.setColor(BG_SIDEBAR_HOV);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Modern TextField with placeholder text and focus border highlight.
     */
    public static class ModernTextField extends JTextField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;
        private boolean focused = false;

        public ModernTextField(String placeholder, int columns) {
            super(columns);
            this.placeholder = placeholder;
            setFont(FONT_BODY);
            setForeground(TEXT_PRIMARY);
            setCaretColor(PRIMARY);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e)   { focused = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.0f));
            g2.setColor(focused ? BORDER_FOCUS : BORDER_SUBTLE);
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 10, 10));
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D gp = (Graphics2D) g.create();
                enableAA(gp);
                gp.setFont(FONT_BODY);
                gp.setColor(new Color(148, 163, 184));
                FontMetrics fm = gp.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                gp.drawString(placeholder, 13, y);
                gp.dispose();
            }
        }
    }

    /**
     * Modern PasswordField with placeholder text and focus border highlight.
     */
    public static class ModernPasswordField extends JPasswordField {
        private static final long serialVersionUID = 1L;
        private final String placeholder;
        private boolean focused = false;

        public ModernPasswordField(String placeholder, int columns) {
            super(columns);
            this.placeholder = placeholder;
            setFont(FONT_BODY);
            setForeground(TEXT_PRIMARY);
            setCaretColor(PRIMARY);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 12, 9, 12));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { focused = true; repaint(); }
                @Override public void focusLost(FocusEvent e)   { focused = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.0f));
            g2.setColor(focused ? BORDER_FOCUS : BORDER_SUBTLE);
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 10, 10));
            g2.dispose();
            super.paintComponent(g);
            if (getPassword().length == 0 && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D gp = (Graphics2D) g.create();
                enableAA(gp);
                gp.setFont(FONT_BODY);
                gp.setColor(new Color(148, 163, 184));
                FontMetrics fm = gp.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                gp.drawString(placeholder, 13, y);
                gp.dispose();
            }
        }
    }

    /**
     * Rounded KPI Stat Card with colored accent strip.
     */
    public static class StatCard extends RoundedPanel {
        private static final long serialVersionUID = 1L;
        private final JLabel valueLabel;
        private final Color accentColor;

        public StatCard(String title, String subtitle, Color accentColor) {
            super(14, BG_CARD, BORDER_SUBTLE);
            this.accentColor = accentColor;
            setLayout(new BorderLayout(4, 2));
            setBorder(new EmptyBorder(14, 18, 14, 16));

            JLabel titleLbl = new JLabel(title.toUpperCase());
            titleLbl.setFont(FONT_SMALL_B);
            titleLbl.setForeground(TEXT_SECONDARY);

            valueLabel = new JLabel("0");
            valueLabel.setFont(new Font(FONT_FAMILY, Font.BOLD, 26));
            valueLabel.setForeground(TEXT_PRIMARY);

            JLabel subLbl = new JLabel(subtitle);
            subLbl.setFont(FONT_SMALL);
            subLbl.setForeground(TEXT_SECONDARY);

            add(titleLbl, BorderLayout.NORTH);
            add(valueLabel, BorderLayout.CENTER);
            add(subLbl, BorderLayout.SOUTH);
        }

        public void setValue(long value) {
            valueLabel.setText(String.valueOf(value));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setColor(accentColor);
            g2.fill(new RoundRectangle2D.Double(6, 14, 4, getHeight() - 28, 4, 4));
            g2.dispose();
        }
    }

    /**
     * Horizontal Segmented Adoption Progress Bar Chart (Available / Pending / Adopted).
     */
    public static class AdoptionRatioBar extends JComponent {
        private static final long serialVersionUID = 1L;
        private long available, pending, adopted;

        public AdoptionRatioBar() {
            setPreferredSize(new Dimension(200, 12));
            setMinimumSize(new Dimension(120, 12));
        }

        public void setCounts(long available, long pending, long adopted) {
            this.available = available;
            this.pending = pending;
            this.adopted = adopted;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(new Color(226, 232, 240));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

            long total = available + pending + adopted;
            if (total > 0) {
                g2.setClip(new RoundRectangle2D.Double(0, 0, w, h, h, h));
                int wAvail = (int) Math.round((available * (double) w) / total);
                int wPend  = (int) Math.round((pending * (double) w) / total);
                int wAdopt = w - wAvail - wPend;

                int x = 0;
                if (wAvail > 0) {
                    g2.setColor(SUCCESS);
                    g2.fillRect(x, 0, wAvail, h);
                    x += wAvail;
                }
                if (wPend > 0) {
                    g2.setColor(WARNING);
                    g2.fillRect(x, 0, wPend, h);
                    x += wPend;
                }
                if (wAdopt > 0) {
                    g2.setColor(INFO);
                    g2.fillRect(x, 0, wAdopt, h);
                }
            }
            g2.dispose();
        }
    }

    /**
     * Styled Pill Label (used for Storage Mode, Role Badge, etc.).
     */
    public static class PillLabel extends JLabel {
        private static final long serialVersionUID = 1L;
        private final Color bg;

        public PillLabel(String text, Color bg, Color fg) {
            super(text);
            this.bg = bg;
            setFont(FONT_SMALL_B);
            setForeground(fg);
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Applies clean modern styling to a JTable and installs a custom rounded pill status renderer.
     */
    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_PRIMARY);
        table.setRowHeight(42);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(241, 245, 249));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SMALL_B);
        header.setForeground(TEXT_SECONDARY);
        header.setBackground(new Color(248, 250, 252));
        header.setPreferredSize(new Dimension(header.getWidth(), 38));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE));

        DefaultTableCellRenderer paddedCell = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean focus, int r, int c) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(t, val, sel, focus, r, c);
                lbl.setBorder(new EmptyBorder(0, 14, 0, 14));
                if (!sel) {
                    lbl.setBackground(r % 2 == 0 ? Color.WHITE : new Color(252, 253, 255));
                }
                if (c == 0) {
                    lbl.setFont(FONT_BOLD);
                    lbl.setForeground(TEXT_SECONDARY);
                    lbl.setText("#" + val);
                } else if (c == 1) {
                    lbl.setFont(FONT_BOLD);
                    lbl.setForeground(TEXT_PRIMARY);
                } else {
                    lbl.setFont(FONT_BODY);
                    lbl.setForeground(TEXT_SECONDARY);
                }
                return lbl;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            if (i == 3) {
                table.getColumnModel().getColumn(i).setCellRenderer(new StatusPillCellRenderer());
            } else {
                table.getColumnModel().getColumn(i).setCellRenderer(paddedCell);
            }
        }
    }

    /**
     * Custom Java2D rounded pill badge renderer for the Status column.
     */
    public static class StatusPillCellRenderer extends JPanel implements javax.swing.table.TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String statusText = "";
        private Color pillBg = BORDER_SUBTLE;
        private Color pillFg = TEXT_PRIMARY;

        public StatusPillCellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            statusText = (value == null) ? "" : value.toString();
            setBackground(isSelected ? PRIMARY_SOFT : (row % 2 == 0 ? Color.WHITE : new Color(252, 253, 255)));

            if ("Available".equalsIgnoreCase(statusText)) {
                pillBg = SUCCESS_BG;
                pillFg = SUCCESS_DARK;
            } else if ("Pending".equalsIgnoreCase(statusText)) {
                pillBg = WARNING_BG;
                pillFg = WARNING_DARK;
            } else if ("Adopted".equalsIgnoreCase(statusText)) {
                pillBg = INFO_BG;
                pillFg = INFO_DARK;
            } else {
                pillBg = BORDER_SUBTLE;
                pillFg = TEXT_PRIMARY;
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            enableAA(g2);
            g2.setFont(FONT_SMALL_B);
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(statusText);
            int pillW = textW + 24;
            int pillH = 24;
            int x = 12;
            int y = (getHeight() - pillH) / 2;

            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Double(x, y, pillW, pillH, pillH, pillH));

            // Small status dot
            g2.setColor(pillFg);
            g2.fillOval(x + 8, y + (pillH - 6) / 2, 6, 6);
            g2.drawString(statusText, x + 18, y + (pillH - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
