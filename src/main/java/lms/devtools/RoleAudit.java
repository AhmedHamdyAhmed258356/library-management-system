package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.model.User;
import lms.service.AuthService;
import lms.ui.MainFrame;
import lms.ui.StaffDialog;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the two roles end to end: the seeded accounts, which screens each role
 * can open, that a librarian is refused the administrator's actions, and that an
 * account created through the Staff accounts screen really signs in and can then
 * be deleted again.
 *
 * Run: java -Dlms.db=data/roleaudit.db -cp "build/classes:lib/*" lms.devtools.RoleAudit
 */
public final class RoleAudit {

    private static final List<String> OUT = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> ERRORS = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> DIALOGS = Collections.synchronizedList(new ArrayList<String>());
    private static final Set<Window> SEEN = Collections.synchronizedSet(new HashSet<Window>());
    private static volatile String fillMode = "dismiss";
    private static volatile String[] pendingAccount = new String[4];

    public static void main(String[] args) throws Exception {
        Database.init(System.getProperty("lms.db", "data/library.db"));
        SchemaBootstrap.ensureSchema();

        Thread.setDefaultUncaughtExceptionHandler((t, e) ->
                ERRORS.add(t.getName() + ": " + e.getClass().getSimpleName() + ": " + e.getMessage()));
        java.awt.Toolkit.getDefaultToolkit().getSystemEventQueue().push(new java.awt.EventQueue() {
            @Override
            protected void dispatchEvent(java.awt.AWTEvent event) {
                try {
                    super.dispatchEvent(event);
                } catch (RuntimeException ex) {
                    ERRORS.add("event thread: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        });
        Thread watcher = new Thread(RoleAudit::watch, "dialog-watcher");
        watcher.setDaemon(true);
        watcher.start();

        User admin = signIn("plan-a", "Admin@2026");
        User desk = signIn("plan-a-desk", "Lib@2026");

        OUT.add("SEED ACCOUNTS: plan-a -> " + describe(admin) + " | plan-a-desk -> " + describe(desk));

        OUT.add("SCREENS administrator: " + screens(admin));
        OUT.add("SCREENS librarian:     " + screens(desk));

        OUT.add("LIBRARIAN TRIES ADMIN ACTIONS:");
        try {
            AuthService.createStaff(desk, "sneaky", "Sneaky Person", "Librarian",
                    "Password@1".toCharArray(), true);
            OUT.add("   create staff account: ALLOWED (bug)");
        } catch (Exception ex) {
            OUT.add("   create staff account: refused - " + ex.getMessage());
        }
        try {
            AuthService.deleteStaff(desk, 1);
            OUT.add("   delete staff account: ALLOWED (bug)");
        } catch (Exception ex) {
            OUT.add("   delete staff account: refused - " + ex.getMessage());
        }
        try {
            AuthService.setActive(desk, 1, false);
            OUT.add("   disable an account: ALLOWED (bug)");
        } catch (Exception ex) {
            OUT.add("   disable an account: refused - " + ex.getMessage());
        }

        // --- create two accounts through the Staff accounts screen ---------------
        MainFrame frame = openFrame(admin);
        String[][] accounts = {
                {"desk_two", "Desk Two", "Librarian", "Deskpass@2026"},
                {"admin_two", "Admin Two", "Administrator", "Adminpass@2026"},
        };
        for (String[] account : accounts) {
            String before = userCount();
            createThroughUi(frame, account);
            OUT.add("CREATE " + account[0] + " (" + account[2] + ") through the screen: users " + before
                    + " -> " + userCount() + " | dialogs: " + join(DIALOGS));
        }

        // --- sign in with each new account --------------------------------------
        for (String[] account : accounts) {
            User created = signIn(account[0], account[3]);
            OUT.add("SIGN IN as " + account[0] + " -> " + describe(created)
                    + " | screens: " + screens(created));
        }

        // --- delete one account through the screen ------------------------------
        SwingUtilities.invokeAndWait(() -> frame.showCard("staff"));
        Thread.sleep(500);
        String before = userCount();
        DIALOGS.clear();
        fillMode = "yes";
        JComponent staffPage = frame.page("staff");
        selectRowByUsername(staffPage, "desk_two");
        JButton delete = findButton(staffPage, "Delete account");
        SwingUtilities.invokeLater(delete::doClick);
        Thread.sleep(1400);
        OUT.add("DELETE desk_two through the screen: users " + before + " -> " + userCount()
                + " | still in the table: " + rowExists(staffPage, "desk_two")
                + " | in the database: " + existsInDb("desk_two")
                + " | dialogs: " + join(DIALOGS) + " | errors: " + join(ERRORS));

        // --- the seeded librarian must survive: it recorded loans ---------------
        DIALOGS.clear();
        selectRowByUsername(staffPage, "plan-a-desk");
        SwingUtilities.invokeLater(delete::doClick);
        Thread.sleep(1400);
        OUT.add("DELETE plan-a-desk (has desk history): users " + userCount()
                + " | dialogs: " + join(DIALOGS));

        // --- a fresh sign-in must still work after all of this -------------------
        OUT.add("SIGN IN after the changes: plan-a -> " + describe(signIn("plan-a", "Admin@2026"))
                + " | admin_two -> " + describe(signIn("admin_two", "Adminpass@2026")));

        System.out.println("---- ROLE AUDIT ----");
        for (String line : OUT) {
            System.out.println(line);
        }
        System.out.println("---- END ----");
        System.exit(0);
    }

    // ------------------------------------------------------------------ helpers

    private static User signIn(String username, String password) {
        try {
            return AuthService.authenticate(username, password.toCharArray());
        } catch (Exception ex) {
            OUT.add("SIGN IN FAILED for " + username + ": " + ex.getMessage());
            return null;
        }
    }

    private static String describe(User user) {
        if (user == null) {
            return "no user";
        }
        return user.username + " / " + user.fullName + " / role " + user.role
                + " / administrator=" + user.isAdministrator() + " / active=" + user.active;
    }

    private static String screens(User user) {
        if (user == null) {
            return "none";
        }
        final List<String> keys = new ArrayList<String>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                MainFrame frame = new MainFrame(user);
                keys.addAll(frame.pageKeys());
                frame.dispose();
            });
        } catch (Exception ex) {
            return "frame failed: " + ex.getMessage();
        }
        return keys.toString();
    }

    private static MainFrame openFrame(User user) throws Exception {
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame(user);
            holder[0].setLocation(0, 0);
            holder[0].setVisible(true);
        });
        Thread.sleep(1200);
        return holder[0];
    }

    private static void createThroughUi(MainFrame frame, String[] account) throws Exception {
        DIALOGS.clear();
        fillMode = "fill";
        pendingAccount = account;
        SwingUtilities.invokeLater(() -> new StaffDialog(frame).setVisible(true));
        Thread.sleep(1600);
        fillMode = "dismiss";
        Thread.sleep(400);
    }

    private static void watch() {
        while (true) {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isVisible() && !SEEN.contains(w)) {
                    SEEN.add(w);
                    handle((JDialog) w);
                }
            }
            try {
                Thread.sleep(120);
            } catch (InterruptedException ex) {
                return;
            }
        }
    }

    private static void handle(final JDialog dialog) {
        JOptionPane pane = findPane(dialog);
        if (pane != null) {
            DIALOGS.add(String.valueOf(pane.getMessage()).replace('\n', ' '));
            SwingUtilities.invokeLater(() -> {
                List<JButton> buttons = new ArrayList<JButton>();
                collect(pane, buttons);
                JButton fallback = null;
                for (JButton button : buttons) {
                    String label = button.getText() == null ? "" : button.getText().trim();
                    if (label.startsWith("Yes") || "OK".equalsIgnoreCase(label)) {
                        button.doClick();
                        return;
                    }
                    if (fallback == null) {
                        fallback = button;
                    }
                }
                if (fallback != null) {
                    fallback.doClick();
                } else {
                    Window w = SwingUtilities.getWindowAncestor(pane);
                    if (w != null) {
                        w.setVisible(false);
                    }
                }
            });
            return;
        }
        if ("fill".equals(fillMode)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                List<JPasswordField> passwords = new ArrayList<JPasswordField>();
                collectPasswords(dialog, passwords);
                List<JComboBox> combos = new ArrayList<JComboBox>();
                collectCombos(dialog, combos);
                if (fields.size() >= 2) {
                    fields.get(0).setText(pendingAccount[0]);
                    fields.get(1).setText(pendingAccount[1]);
                }
                if (!combos.isEmpty()) {
                    combos.get(0).setSelectedItem(pendingAccount[2]);
                }
                if (!passwords.isEmpty()) {
                    passwords.get(0).setText(pendingAccount[3]);
                }
                click(dialog, "Create account");
            });
        } else {
            SwingUtilities.invokeLater(() -> click(dialog, "Cancel"));
        }
    }

    private static void click(Container root, String label) {
        List<JButton> buttons = new ArrayList<JButton>();
        collect(root, buttons);
        for (JButton button : buttons) {
            if (label.equals(button.getText() == null ? "" : button.getText().trim())) {
                button.doClick();
                return;
            }
        }
    }

    private static void selectRowByUsername(Component page, String username) throws Exception {
        final JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] == null) {
            return;
        }
        final JTable table = holder[0];
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 0; i < table.getRowCount(); i++) {
                Object value = table.getValueAt(i, 1);
                if (value != null && username.equals(value.toString())) {
                    table.setRowSelectionInterval(i, i);
                    return;
                }
            }
        });
        Thread.sleep(200);
    }

    private static boolean rowExists(Component page, String username) {
        JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] == null) {
            return false;
        }
        for (int i = 0; i < holder[0].getRowCount(); i++) {
            Object value = holder[0].getValueAt(i, 1);
            if (value != null && username.equals(value.toString())) {
                return true;
            }
        }
        return false;
    }

    private static void collect(Component root, List<JButton> out) {
        if (root instanceof JButton) {
            out.add((JButton) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collect(child, out);
            }
        }
    }

    private static void collectFields(Component root, List<JTextField> out) {
        if (root instanceof JTextField && !(root instanceof JPasswordField)) {
            out.add((JTextField) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collectFields(child, out);
            }
        }
    }

    private static void collectPasswords(Component root, List<JPasswordField> out) {
        if (root instanceof JPasswordField) {
            out.add((JPasswordField) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collectPasswords(child, out);
            }
        }
    }

    private static void collectCombos(Component root, List<JComboBox> out) {
        if (root instanceof JComboBox) {
            out.add((JComboBox) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collectCombos(child, out);
            }
        }
    }

    private static JOptionPane findPane(Component root) {
        if (root instanceof JOptionPane) {
            return (JOptionPane) root;
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                JOptionPane found = findPane(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void findTable(Component root, JTable[] holder) {
        if (holder[0] != null) {
            return;
        }
        if (root instanceof JTable) {
            holder[0] = (JTable) root;
            return;
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                findTable(child, holder);
            }
        }
    }

    private static JButton findButton(Component page, String label) {
        List<JButton> buttons = new ArrayList<JButton>();
        collect(page, buttons);
        for (JButton button : buttons) {
            if (label.equals(button.getText() == null ? "" : button.getText().trim())) {
                return button;
            }
        }
        throw new IllegalStateException("No button " + label);
    }

    private static String existsInDb(String username) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM Users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Integer.toString(rs.getInt(1)) : "?";
            }
        } catch (Exception ex) {
            return "lookup failed: " + ex.getMessage();
        }
    }

    private static String userCount() {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("SELECT count(*) FROM Users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Integer.toString(rs.getInt(1)) : "?";
        } catch (Exception ex) {
            return "count failed: " + ex.getMessage();
        }
    }

    private static String join(List<String> items) {
        if (items.isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (String item : items) {
            if (sb.length() > 0) {
                sb.append(" ; ");
            }
            sb.append(item);
        }
        return sb.toString();
    }

    private RoleAudit() {
    }
}
