package lms.ui;

import lms.db.Database;
import lms.model.User;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The main window: a fixed header, a role-aware navigation rail and a content
 * area that swaps one screen at a time. Screens are created once and refreshed
 * whenever they are opened, so the numbers on the screen are always the numbers
 * in the database.
 */
public class MainFrame extends JFrame {

    public final User user;

    private final JPanel content = new JPanel(new CardLayout());
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private final JPanel navRail = new JPanel();
    private final JLabel footNote = new JLabel();

    public MainFrame(User user) {
        super("Library Management System");
        this.user = user;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG);

        add(header(), BorderLayout.NORTH);
        add(navRail(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);

        registerPages();
        // The window never opens larger than the screen: on a laptop that is
        // shorter than the design size the bottom of the window, and with it the
        // status line, would sit off-screen.
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int width = Math.min(1500, Math.max(900, screen.width - 40));
        int height = Math.min(860, Math.max(620, screen.height - 80));
        setSize(width, height);
        setMinimumSize(new Dimension(Math.min(1180, width), Math.min(700, height)));
        setLocationRelativeTo(null);
        showCard("dashboard");
        refreshFooter();
    }

    private String firstKey() {
        return pages.keySet().iterator().next();
    }

    private void registerPages() {
        addPage("dashboard",   new DashboardPanel(this));
        addPage("catalogue",   new BooksPanel(this));
        addPage("authors",     new AuthorsPanel(this));
        addPage("categories",  new CategoriesPanel(this));
        addPage("students",    new StudentsPanel(this));
        addPage("circulation", new CirculationPanel(this));
        addPage("loans",       new LoansPanel(this, LoansPanel.Mode.OPEN));
        addPage("overdue",     new LoansPanel(this, LoansPanel.Mode.OVERDUE));
        if (user.isAdministrator()) {
            addPage("staff", new UsersPanel(this));
        }
    }

    private void addPage(String key, JComponent page) {
        pages.put(key, page);
        content.add(page, key);
    }

    /** Opens one screen and reloads it. Also used by the demo capture tool. */
    public void showCard(String key) {
        JComponent page = pages.get(key);
        if (page == null) {
            return;
        }
        ((CardLayout) content.getLayout()).show(content, key);
        for (Map.Entry<String, NavButton> entry : navButtons.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(key));
        }
        if (page instanceof Refreshable) {
            ((Refreshable) page).refresh();
        }
        refreshFooter();
    }

    /** The screens this signed-in account can open, in menu order. Used by the audit tools. */
    public java.util.List<String> pageKeys() {
        return new java.util.ArrayList<String>(pages.keySet());
    }

    public JComponent page(String key) {
        return pages.get(key);
    }

    /** Reloads the counters in the window footer. Screens call it after they change data. */
    public void refreshFooter() {
        try {
            int[] stats = LibraryService.statistics();
            footNote.setText("  " + stats[0] + " titles  ·  " + stats[1] + " copies on the shelf  ·  "
                    + stats[2] + " books on loan  ·  " + stats[3] + " overdue          database: "
                    + Database.fileName());
        } catch (ServiceException ex) {
            footNote.setText("  " + ex.getMessage());
        }
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(14, 26, 14, 22)));

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);
        JLabel title = new JLabel("Library Management System");
        title.setFont(Theme.font(Font.BOLD, 17));
        title.setForeground(Theme.INK);
        JLabel sub = new JLabel("Borg El Arab Technological University  ·  Java Programming  ·  Assignment 2");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.MUTED);
        left.add(title);
        left.add(Box.createVerticalStrut(3));
        left.add(sub);

        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.setOpaque(false);
        JLabel who = new JLabel(user.fullName + "  ");
        who.setFont(Theme.font(Font.BOLD, 12));
        who.setForeground(Theme.INK);
        JLabel role = UiKit.pill(user.role.toUpperCase(),
                user.isAdministrator() ? new Color(0xE7F0F9) : new Color(0xEDF6EF),
                user.isAdministrator() ? Theme.ACCENT_DRK : Theme.OK);
        JButton signOut = UiKit.secondary("Sign out");
        signOut.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        right.add(who);
        right.add(role);
        right.add(Box.createHorizontalStrut(16));
        right.add(signOut);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel navRail() {
        navRail.setLayout(new BoxLayout(navRail, BoxLayout.Y_AXIS));
        navRail.setBackground(Theme.NAVY);
        navRail.setPreferredSize(new Dimension(232, 0));
        navRail.setBorder(BorderFactory.createEmptyBorder(18, 0, 18, 0));

        section("Overview");
        nav("dashboard", "Dashboard");

        section("Catalogue");
        nav("catalogue", "Books");
        nav("authors", "Authors");
        nav("categories", "Categories");

        section("Circulation");
        nav("students", "Students");
        nav("circulation", "Borrow and return");
        nav("loans", "Current loans");
        nav("overdue", "Overdue");

        if (user.isAdministrator()) {
            section("Administration");
            nav("staff", "Staff accounts");
        }
        navRail.add(Box.createVerticalGlue());
        return navRail;
    }

    private void section(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(Theme.font(Font.BOLD, 9));
        label.setForeground(new Color(0x71869C));
        label.setBorder(BorderFactory.createEmptyBorder(16, 24, 6, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        navRail.add(label);
    }

    private void nav(String key, String text) {
        NavButton button = new NavButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        button.addActionListener(e -> showCard(key));
        navButtons.put(key, button);
        navRail.add(button);
    }

    private JPanel footer() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Color.WHITE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(6, 8, 6, 14)));
        footNote.setFont(Theme.font(Font.PLAIN, 10));
        footNote.setForeground(Theme.MUTED);
        footer.add(footNote, BorderLayout.WEST);
        JLabel right = new JLabel("Java 8  ·  Swing  ·  JDBC  ·  SQLite   ");
        right.setFont(Theme.font(Font.PLAIN, 10));
        right.setForeground(Theme.MUTED);
        footer.add(right, BorderLayout.EAST);
        return footer;
    }

    /** A flat navigation item drawn by hand so it matches the rail instead of the platform look. */
    static final class NavButton extends JButton {
        private boolean selected;
        private boolean hover;

        NavButton(String text) {
            super(text);
            setFont(Theme.font(Font.PLAIN, 13));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 12));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setForeground(new Color(0xB9C6D4));
            setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
            setForeground(selected ? Color.WHITE : new Color(0xB9C6D4));
            setFont(Theme.font(selected ? Font.BOLD : Font.PLAIN, 13));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(selected ? Theme.NAVY_SOFT : (hover ? new Color(0x1A2E44) : Theme.NAVY));
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (selected) {
                g2.setColor(Theme.GOLD);
                g2.fillRect(0, 0, 3, getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
