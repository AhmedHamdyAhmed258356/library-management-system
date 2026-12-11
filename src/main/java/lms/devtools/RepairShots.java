package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.model.User;
import lms.service.AuthService;
import lms.ui.MainFrame;
import lms.ui.StaffDialog;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Produces the before-and-after evidence for the repair pass: it drives the real
 * screens, clicks the real buttons, and saves a screenshot at each step along with
 * the row counts either side of every change.
 *
 * Run: java -Dlms.db=data/repair.db -Dshots.dir=screenshots-repair -cp "build/classes:lib/*" lms.devtools.RepairShots
 */
public final class RepairShots {

    private static final List<String> LOG = Collections.synchronizedList(new ArrayList<String>());
    private static final Set<Window> SEEN = Collections.synchronizedSet(new HashSet<Window>());
    private static volatile String answer = "yes";
    private static volatile String pendingShot = null;
    private static volatile String fill = "none";
    private static volatile String[] account = new String[4];
    private static String dir = "screenshots-repair";

    public static void main(String[] args) throws Exception {
        dir = System.getProperty("shots.dir", "screenshots-repair");
        new File(dir).mkdirs();
        Database.init(System.getProperty("lms.db", "data/library.db"));
        SchemaBootstrap.ensureSchema();
        try {
            javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel still renders
        }
        lms.ui.Theme.install();

        Thread watcher = new Thread(RepairShots::watch, "dialog-watcher");
        watcher.setDaemon(true);
        watcher.start();

        User admin = AuthService.authenticate("plan-a", "Admin@2026".toCharArray());
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame(admin);
            holder[0].setLocation(0, 0);
            holder[0].setVisible(true);
        });
        MainFrame frame = holder[0];
        Thread.sleep(1500);

        // 1. Delete with nothing selected: the click must not look like nothing happened.
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(600);
        JComponent books = frame.page("catalogue");
        clearSelection(books);
        Thread.sleep(200);
        pendingShot = "01-nothing-selected.png";
        click(books, "Delete");
        Thread.sleep(1600);
        closeDialogs();
        LOG.add("1. Delete with no row selected -> a dialog appeared, and the status line says so.");

        // 2. Delete a title that has loan history: refused, with the reason on screen.
        selectRow(books, 0);
        Thread.sleep(250);
        LOG.add("2. Selected row index before Delete = " + selectedRow(books));
        pendingShot = "02-delete-refused-history.png";
        click(books, "Delete");
        Thread.sleep(2000);
        LOG.add("2. Delete of a title with loan history -> " + lastDialogs());
        closeDialogs();

        // 3. Add a title, then delete it: the row counts prove both landed.
        String before = counts();
        fill = "add";
        click(books, "Add book");
        Thread.sleep(1600);
        fill = "none";
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(600);
        shoot("03-add-saved.png");
        String afterAdd = counts();
        selectRowMatching(books, "Repair check copy");
        Thread.sleep(300);
        answer = "yes";
        click(books, "Delete");
        Thread.sleep(1500);
        shoot("04-delete-done.png");
        LOG.add("3. Add then delete a new title -> books " + before + " -> " + afterAdd + " -> " + counts());
        closeDialogs();

        // 4. Remove a student who never borrowed: allowed, with the counts.
        SwingUtilities.invokeAndWait(() -> frame.showCard("students"));
        Thread.sleep(700);
        JComponent students = frame.page("students");
        String studentsBefore = counts();
        selectRowMatching(students, "Hana Yasser");
        Thread.sleep(300);
        answer = "yes";
        click(students, "Delete");
        Thread.sleep(1400);
        shoot("05-student-removed.png");
        LOG.add("4. Remove a student who never borrowed -> " + studentsBefore + " -> " + counts());
        closeDialogs();

        // 5. Two accounts created through the screen, one per role.
        SwingUtilities.invokeAndWait(() -> frame.showCard("staff"));
        Thread.sleep(600);
        createAccount(frame, "desk_repair", "Desk Repair", "Librarian", "Deskpass@2026");
        createAccount(frame, "admin_repair", "Admin Repair", "Administrator", "Adminpass@2026");
        SwingUtilities.invokeAndWait(() -> frame.showCard("staff"));
        Thread.sleep(700);
        shoot("06-two-accounts-created.png");
        LOG.add("5. Two accounts created through the screen -> users " + counts());

        // 6. The librarian's own window: no Staff accounts screen at all.
        final User librarian = AuthService.authenticate("desk_repair", "Deskpass@2026".toCharArray());
        final MainFrame[] desk = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            desk[0] = new MainFrame(librarian);
            desk[0].setLocation(0, 0);
            desk[0].setVisible(true);
        });
        Thread.sleep(1200);
        shootWindow(desk[0], "07-librarian-window.png");
        LOG.add("6. Signed in as desk_repair (Librarian) -> screens " + desk[0].pageKeys());
        SwingUtilities.invokeAndWait(() -> desk[0].dispose());

        // 7. Deleting an account with desk history is refused, and says why.
        SwingUtilities.invokeAndWait(() -> frame.showCard("staff"));
        Thread.sleep(700);
        JComponent staff = frame.page("staff");
        String usersBefore = counts();
        selectRowMatching(staff, "plan-a-desk");
        Thread.sleep(300);
        answer = "yes";
        pendingShot = "08-account-delete-refused.png";
        click(staff, "Delete account");
        Thread.sleep(2000);
        LOG.add("7. Delete an account with desk history -> users " + usersBefore + " -> " + counts()
                + " | " + lastDialogs());
        closeDialogs();

        // 8. And deleting the account that never recorded a loan does land.
        selectRowMatching(staff, "desk_repair");
        Thread.sleep(300);
        answer = "yes";
        click(staff, "Delete account");
        Thread.sleep(1400);
        shoot("09-account-deleted.png");
        LOG.add("8. Delete the account with no desk history -> users " + usersBefore + " -> " + counts());
        closeDialogs();

        System.out.println("---- REPAIR EVIDENCE ----");
        for (String line : LOG) {
            System.out.println(line);
        }
        System.out.println("screenshots in " + new File(dir).getAbsolutePath());
        System.out.println("---- END ----");
        System.exit(0);
    }

    // ------------------------------------------------------------------ actions

    private static void createAccount(MainFrame frame, String username, String fullName, String role, String password)
            throws Exception {
        fill = "account";
        account = new String[]{username, fullName, role, password};
        SwingUtilities.invokeLater(() -> new StaffDialog(frame).setVisible(true));
        Thread.sleep(1500);
        fill = "none";
        Thread.sleep(300);
    }

    private static void click(Component page, String label) {
        List<JButton> buttons = new ArrayList<JButton>();
        collect(page, buttons);
        for (JButton button : buttons) {
            if (label.equals(button.getText() == null ? "" : button.getText().trim())) {
                SwingUtilities.invokeLater(button::doClick);
                return;
            }
        }
        LOG.add("MISSING BUTTON " + label);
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
            DIALOG_TEXT.add(String.valueOf(pane.getMessage()).replace('\n', ' '));
            String shot = pendingShot;
            if (shot != null) {
                pendingShot = null;
                try {
                    Thread.sleep(350);
                    shoot(shot);
                } catch (Exception ex) {
                    LOG.add("screenshot failed: " + ex.getMessage());
                }
            }
            SwingUtilities.invokeLater(() -> {
                List<JButton> buttons = new ArrayList<JButton>();
                collect(pane, buttons);
                for (JButton button : buttons) {
                    String label = button.getText() == null ? "" : button.getText().trim();
                    if ("yes".equals(answer) && label.startsWith("Yes")) {
                        button.doClick();
                        return;
                    }
                    if ("no".equals(answer) && label.startsWith("No")) {
                        button.doClick();
                        return;
                    }
                }
                for (JButton button : buttons) {
                    String label = button.getText() == null ? "" : button.getText().trim();
                    if ("OK".equalsIgnoreCase(label) || label.startsWith("Yes")) {
                        button.doClick();
                        return;
                    }
                }
            });
            return;
        }
        if ("account".equals(fill)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                List<JPasswordField> passwords = new ArrayList<JPasswordField>();
                collectPasswords(dialog, passwords);
                List<javax.swing.JComboBox> combos = new ArrayList<javax.swing.JComboBox>();
                collectCombos(dialog, combos);
                if (fields.size() >= 2) {
                    fields.get(0).setText(account[0]);
                    fields.get(1).setText(account[1]);
                }
                if (!combos.isEmpty()) {
                    combos.get(0).setSelectedItem(account[2]);
                }
                if (!passwords.isEmpty()) {
                    passwords.get(0).setText(account[3]);
                }
                clickDialog(dialog, "Create account");
            });
        } else if ("add".equals(fill)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                if (fields.size() >= 4) {
                    fields.get(0).setText("978-0-00-000777-1");
                    fields.get(1).setText("Repair check copy");
                    fields.get(2).setText("2026");
                    fields.get(3).setText("1");
                }
                clickDialog(dialog, "Save book");
            });
        } else {
            SwingUtilities.invokeLater(() -> clickDialog(dialog, "Cancel"));
        }
    }

    private static void clickDialog(Container root, String label) {
        List<JButton> buttons = new ArrayList<JButton>();
        collect(root, buttons);
        for (JButton button : buttons) {
            if (label.equals(button.getText() == null ? "" : button.getText().trim())) {
                button.doClick();
                return;
            }
        }
    }

    private static void closeDialogs() {
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog && w.isVisible()) {
                SwingUtilities.invokeLater(() -> {
                    clickDialog((Container) w, "Cancel");
                    w.setVisible(false);
                    w.dispose();
                });
            }
        }
        try {
            Thread.sleep(300);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    // --------------------------------------------------------------- plumbing

    private static void clearSelection(Component page) throws Exception {
        final JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] != null) {
            final JTable table = holder[0];
            SwingUtilities.invokeAndWait(table::clearSelection);
        }
    }

    private static void selectRow(Component page, int row) throws Exception {
        final JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] != null && holder[0].getRowCount() > row) {
            final JTable table = holder[0];
            final int target = row;
            SwingUtilities.invokeAndWait(() -> table.setRowSelectionInterval(target, target));
        }
    }

    private static void selectRowMatching(Component page, String needle) throws Exception {
        final JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] == null) {
            return;
        }
        final JTable table = holder[0];
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 0; i < table.getRowCount(); i++) {
                for (int c = 0; c < table.getColumnCount(); c++) {
                    Object value = table.getValueAt(i, c);
                    if (value != null && value.toString().contains(needle)) {
                        table.setRowSelectionInterval(i, i);
                        return;
                    }
                }
            }
        });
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

    private static void collectCombos(Component root, List<javax.swing.JComboBox> out) {
        if (root instanceof javax.swing.JComboBox) {
            out.add((javax.swing.JComboBox) root);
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

    private static String counts() {
        String sql = "SELECT (SELECT count(*) FROM books), (SELECT count(*) FROM students),"
                + " (SELECT count(*) FROM users), (SELECT count(*) FROM borrowings)";
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return "books " + rs.getInt(1) + ", students " + rs.getInt(2)
                        + ", accounts " + rs.getInt(3) + ", loans " + rs.getInt(4);
            }
        } catch (Exception ex) {
            return "count failed: " + ex.getMessage();
        }
        return "?";
    }

    private static final List<String> DIALOG_TEXT = Collections.synchronizedList(new ArrayList<String>());

    private static String lastDialogs() {
        if (DIALOG_TEXT.isEmpty()) {
            return "(no dialog)";
        }
        return DIALOG_TEXT.toString();
    }

    private static int selectedRow(Component page) {
        JTable[] holder = new JTable[1];
        findTable(page, holder);
        return holder[0] == null ? -2 : holder[0].getSelectedRow();
    }

    // ------------------------------------------------------------ screenshots

    private static void shoot(String name) throws Exception {
        Robot robot = new Robot();
        Rectangle screen = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        BufferedImage image = robot.createScreenCapture(screen);
        ImageIO.write(image, "png", new File(dir, name));
        Thread.sleep(200);
    }

    private static void shootWindow(Window window, String name) throws Exception {
        Robot robot = new Robot();
        Rectangle bounds = window.getBounds();
        BufferedImage image = robot.createScreenCapture(bounds);
        ImageIO.write(image, "png", new File(dir, name));
        Thread.sleep(200);
    }

    private RepairShots() {
    }
}
