package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.db.SeedData;
import lms.model.User;
import lms.service.AuthService;
import lms.ui.CirculationPanel;
import lms.ui.LoginFrame;
import lms.ui.MainFrame;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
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
 * Walks the desk workflow exactly as a member of staff does, through the real
 * screens, and records what the program actually did at each step: sign-in for
 * both roles, registering a book and a student, borrowing, the two refusals, and
 * the return. Numbers are read from the database before and after every step.
 *
 * Run: java -Dlms.db=data/flow.db -Dshots.dir=screenshots-flow -cp "build/classes:lib/*" lms.devtools.FlowCheck
 */
public final class FlowCheck {

    private static final List<String> LOG = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> DIALOGS = Collections.synchronizedList(new ArrayList<String>());
    private static final Set<Window> SEEN = Collections.synchronizedSet(new HashSet<Window>());
    private static volatile String pendingShot = null;
    private static volatile String fill = "none";
    private static volatile String[] values = new String[0];
    private static String dir = "screenshots-flow";

    public static void main(String[] args) throws Exception {
        dir = System.getProperty("shots.dir", "screenshots-flow");
        new File(dir).mkdirs();
        Database.init(System.getProperty("lms.db", "data/library.db"));
        SchemaBootstrap.ensureSchema();
        if (!SeedData.isSeeded()) {
            SeedData.seed();
        }
        try {
            javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel still renders
        }
        lms.ui.Theme.install();

        Thread watcher = new Thread(FlowCheck::watch, "dialog-watcher");
        watcher.setDaemon(true);
        watcher.start();

        // 1. both roles, through the sign-in screen
        String adminRole = signInThroughScreen("plan-a", "Admin@2026", "01-signin-administrator.png");
        String deskRole = signInThroughScreen("plan-a-desk", "Lib@2026", "02-signin-librarian.png");
        LOG.add("1. Sign-in screen: plan-a -> " + adminRole + " ; plan-a-desk -> " + deskRole);

        User admin = AuthService.authenticate("plan-a", "Admin@2026".toCharArray());
        final MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame(admin);
            holder[0].setLocation(0, 0);
            holder[0].setVisible(true);
        });
        MainFrame frame = holder[0];
        Thread.sleep(1400);

        // 2. register a book with its author and category
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(500);
        JComponent books = frame.page("catalogue");
        String booksBefore = scalar("SELECT count(*) FROM Books");
        fill = "book";
        values = new String[]{"978-0-00-001234-5", "Flow check title", "2026", "3"};
        click(books, "Add book");
        Thread.sleep(1600);
        fill = "none";
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(600);
        shoot("03-book-registered.png");
        LOG.add("2. Book registered through the screen: books " + booksBefore + " -> " + scalar("SELECT count(*) FROM Books")
                + " | saved row: " + one("SELECT b.title || ' / author ' || a.author_name || ' / category ' || c.category_name"
                + " || ' / copies ' || b.total_copies || ' / on shelf ' || b.available_copies FROM Books b"
                + " JOIN Authors a ON a.author_id = b.author_id JOIN Categories c ON c.category_id = b.category_id"
                + " WHERE b.isbn = '978-0-00-001234-5'"));

        // 2b. a new author and a new category, so a book can carry its own
        SwingUtilities.invokeAndWait(() -> frame.showCard("authors"));
        Thread.sleep(500);
        JComponent authors = frame.page("authors");
        String authorsBefore = scalar("SELECT count(*) FROM Authors");
        fill = "author";
        values = new String[]{"Flow Check Author", "Egyptian"};
        click(authors, "Add author");
        Thread.sleep(1600);
        fill = "none";
        SwingUtilities.invokeAndWait(() -> frame.showCard("authors"));
        Thread.sleep(600);
        shoot("02b-author-added.png");
        LOG.add("2b. Author registered through the screen: authors " + authorsBefore + " -> "
                + scalar("SELECT count(*) FROM Authors") + " | saved row: "
                + one("SELECT author_name || ' / ' || COALESCE(nationality, '-') FROM Authors WHERE author_name = 'Flow Check Author'"));

        SwingUtilities.invokeAndWait(() -> frame.showCard("categories"));
        Thread.sleep(500);
        JComponent categories = frame.page("categories");
        String categoriesBefore = scalar("SELECT count(*) FROM Categories");
        fill = "category";
        values = new String[]{"Flow Check Category"};
        click(categories, "Add category");
        Thread.sleep(1600);
        fill = "none";
        SwingUtilities.invokeAndWait(() -> frame.showCard("categories"));
        Thread.sleep(600);
        shoot("02c-category-added.png");
        LOG.add("2c. Category registered through the screen: categories " + categoriesBefore + " -> "
                + scalar("SELECT count(*) FROM Categories") + " | saved row: "
                + one("SELECT category_name FROM Categories WHERE category_name = 'Flow Check Category'"));

        // 3. register a student
        SwingUtilities.invokeAndWait(() -> frame.showCard("students"));
        Thread.sleep(500);
        JComponent students = frame.page("students");
        String studentsBefore = scalar("SELECT count(*) FROM Students");
        fill = "student";
        values = new String[]{"2420099", "Flow Check Student", "flow.check@batu.edu.eg", "+201000000099"};
        click(students, "Register student");
        Thread.sleep(1600);
        fill = "none";
        SwingUtilities.invokeAndWait(() -> frame.showCard("students"));
        Thread.sleep(600);
        shoot("04-student-registered.png");
        LOG.add("3. Student registered through the screen: students " + studentsBefore + " -> "
                + scalar("SELECT count(*) FROM Students") + " | saved row: "
                + one("SELECT faculty_code || ' / ' || full_name || ' / ' || status FROM Students WHERE faculty_code = '2420099'"));

        // 4. borrow: student code and book name typed into the two boxes
        SwingUtilities.invokeAndWait(() -> frame.showCard("circulation"));
        Thread.sleep(600);
        JComponent circ = frame.page("circulation");
        String shelfBefore = one("SELECT available_copies FROM Books WHERE isbn = '978-0-00-001234-5'");
        String loansBefore = scalar("SELECT count(*) FROM Borrowings WHERE return_date IS NULL");
        type(circ, 0, "2420099");
        type(circ, 1, "Flow check title");
        Thread.sleep(900);
        shoot("05-student-and-book-found.png");
        click(circ, "Record loan");
        Thread.sleep(1500);
        shoot("06-loan-recorded.png");
        String shelfAfter = one("SELECT available_copies FROM Books WHERE isbn = '978-0-00-001234-5'");
        String loansAfter = scalar("SELECT count(*) FROM Borrowings WHERE return_date IS NULL");
        LOG.add("4. Borrow with code + book name: open loans " + loansBefore + " -> " + loansAfter
                + " | copies on the shelf " + shelfBefore + " -> " + shelfAfter
                + " | saved loan: " + one("SELECT br.borrowing_id || ' / ' || s.faculty_code || ' / ' || b.title"
                + " || ' / borrowed ' || br.borrow_date || ' / due ' || br.due_date || ' / recorded by ' || u.username"
                + " FROM Borrowings br JOIN Students s ON s.student_id = br.student_id"
                + " JOIN Books b ON b.book_id = br.book_id JOIN Users u ON u.user_id = br.processed_by"
                + " WHERE br.return_date IS NULL AND s.faculty_code = '2420099'")
                + " | on screen: " + lastDialogs());

        // 5. a suspended student must be refused
        DIALOGS.clear();
        type(circ, 0, "2420004");
        type(circ, 1, "Clean Code");
        Thread.sleep(800);
        click(circ, "Record loan");
        Thread.sleep(1400);
        shoot("07-suspended-refused.png");
        LOG.add("5. Suspended student (2420004) borrowing: note on screen = " + notes(circ) + " ; open loans " + scalar("SELECT count(*) FROM Borrowings WHERE return_date IS NULL")
                + " | on screen: " + lastDialogs());
        DIALOGS.clear();

        // 6. a title with no copies left must be refused
        exec("UPDATE Books SET available_copies = 0 WHERE title LIKE 'Clean Code%'");
        String cleanCodeShelf = one("SELECT available_copies FROM Books WHERE title LIKE 'Clean Code%'");
        type(circ, 0, "2420002");
        type(circ, 1, "Clean Code");
        Thread.sleep(800);
        click(circ, "Record loan");
        Thread.sleep(1400);
        shoot("08-no-copies-refused.png");
        LOG.add("6. Title with 0 copies on the shelf (" + cleanCodeShelf + "): open loans "
                + scalar("SELECT count(*) FROM Borrowings WHERE return_date IS NULL") + " | on screen: " + lastDialogs());
        DIALOGS.clear();
        exec("UPDATE Books SET available_copies = total_copies - (SELECT count(*) FROM Borrowings br"
                + " WHERE br.book_id = Books.book_id AND br.return_date IS NULL) WHERE title LIKE 'Clean Code%'");

        // 7. the return closes the loan and puts the copy back
        String shelfBeforeReturn = one("SELECT available_copies FROM Books WHERE isbn = '978-0-00-001234-5'");
        SwingUtilities.invokeAndWait(() -> frame.showCard("circulation"));
        Thread.sleep(700);
        selectRowMatching(circ, "2420099");
        Thread.sleep(300);
        click(circ, "Return the selected book");
        Thread.sleep(1500);
        shoot("09-returned.png");
        LOG.add("7. Return through the screen: copies on the shelf " + shelfBeforeReturn + " -> "
                + one("SELECT available_copies FROM Books WHERE isbn = '978-0-00-001234-5'")
                + " | loan row: " + one("SELECT 'return_date ' || COALESCE(br.return_date, 'still open') || ' / status ' || br.status"
                + " FROM Borrowings br JOIN Students s ON s.student_id = br.student_id"
                + " JOIN Books b ON b.book_id = br.book_id WHERE s.faculty_code = '2420099' AND b.isbn = '978-0-00-001234-5'")
                + " | open loans " + scalar("SELECT count(*) FROM Borrowings WHERE return_date IS NULL")
                + " | on screen: " + lastDialogs());

        System.out.println("---- FLOW CHECK ----");
        for (String line : LOG) {
            System.out.println(line);
        }
        System.out.println("screenshots in " + new File(dir).getAbsolutePath());
        System.out.println("---- END ----");
        System.exit(0);
    }

    // ------------------------------------------------------------------ actions

    private static String signInThroughScreen(String username, String password, String shot) throws Exception {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        Thread.sleep(1500);
        Window login = visibleWindow("Sign in");
        if (login == null) {
            for (Window w : Window.getWindows()) {
                if (w instanceof Frame && w.isVisible() && !(w instanceof MainFrame)) {
                    login = w;
                    break;
                }
            }
        }
        if (login == null) {
            return "no sign-in window";
        }
        final Window window = login;
        List<JTextField> fields = new ArrayList<JTextField>();
        collectFields(window, fields);
        List<JPasswordField> passwords = new ArrayList<JPasswordField>();
        collectPasswords(window, passwords);
        SwingUtilities.invokeAndWait(() -> {
            if (!fields.isEmpty()) {
                fields.get(0).setText(username);
            }
            if (!passwords.isEmpty()) {
                passwords.get(0).setText(password);
            }
        });
        click(window, "Sign in");
        Thread.sleep(2000);
        shoot(shot);
        String role = "";
        for (Window w : Window.getWindows()) {
            if (w instanceof MainFrame && w.isVisible()) {
                role = roleLabel(w);
                final Window main = w;
                SwingUtilities.invokeAndWait(main::dispose);
            }
        }
        if (window.isVisible()) {
            SwingUtilities.invokeAndWait(window::dispose);
        }
        Thread.sleep(400);
        return role.isEmpty() ? "no window after sign-in (" + lastDialogs() + ")" : role;
    }

    private static String roleLabel(Window frame) {
        List<JLabel> labels = new ArrayList<JLabel>();
        collectLabels(frame, labels);
        for (JLabel label : labels) {
            String text = label.getText() == null ? "" : label.getText().trim();
            if ("ADMINISTRATOR".equals(text) || "LIBRARIAN".equals(text)) {
                return text;
            }
        }
        return "signed in, role label not found";
    }

    private static Window visibleWindow(String title) {
        for (Window w : Window.getWindows()) {
            if (w instanceof Frame && w.isVisible()) {
                String name = ((Frame) w).getTitle();
                if (name != null && name.contains(title)) {
                    return w;
                }
            }
        }
        return null;
    }

    private static void type(JComponent page, int fieldIndex, String text) throws Exception {
        List<JTextField> fields = new ArrayList<JTextField>();
        collectFields(page, fields);
        if (fields.size() <= fieldIndex) {
            LOG.add("MISSING FIELD " + fieldIndex);
            return;
        }
        JTextField field = fields.get(fieldIndex);
        SwingUtilities.invokeAndWait(() -> {
            field.setText(text);
            field.postActionEvent();
        });
        Thread.sleep(700);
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
            DIALOGS.add(String.valueOf(pane.getMessage()).replace('\n', ' '));
            if ("author".equals(fill) || "category".equals(fill)) {
                final boolean authorForm = "author".equals(fill);
                SwingUtilities.invokeLater(() -> {
                    List<JTextField> fields = new ArrayList<JTextField>();
                    collectFields(pane, fields);
                    for (int i = 0; i < fields.size(); i++) {
                        String value = i < values.length ? values[i] : values[values.length - 1];
                        fields.get(i).setText(value);
                    }
                    List<JButton> buttons = new ArrayList<JButton>();
                    collect(pane, buttons);
                    for (JButton button : buttons) {
                        String label = button.getText() == null ? "" : button.getText().trim();
                        if ("OK".equalsIgnoreCase(label) || label.startsWith("Yes")) {
                            button.doClick();
                            return;
                        }
                    }
                    if (!authorForm) {
                        Window w = SwingUtilities.getWindowAncestor(pane);
                        if (w != null) {
                            w.setVisible(false);
                        }
                    }
                });
                return;
            }
            String shot = pendingShot;
            if (shot != null) {
                pendingShot = null;
                try {
                    Thread.sleep(300);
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
                    if (label.startsWith("Yes") || "OK".equalsIgnoreCase(label)) {
                        button.doClick();
                        return;
                    }
                }
                Window w = SwingUtilities.getWindowAncestor(pane);
                if (w != null) {
                    w.setVisible(false);
                }
            });
            return;
        }
        if ("book".equals(fill)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                if (fields.size() >= 4) {
                    fields.get(0).setText(values[0]);
                    fields.get(1).setText(values[1]);
                    fields.get(2).setText(values[2]);
                    fields.get(3).setText(values[3]);
                }
                click(dialog, "Save book");
            });
        } else if ("student".equals(fill)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                for (int i = 0; i < values.length && i < fields.size(); i++) {
                    fields.get(i).setText(values[i]);
                }
                click(dialog, "Save student");
            });
        } else {
            SwingUtilities.invokeLater(() -> click(dialog, "Cancel"));
        }
    }

    // --------------------------------------------------------------- plumbing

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
        Thread.sleep(250);
    }

    private static String scalar(String sql) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? String.valueOf(rs.getObject(1)) : "none";
        } catch (Exception ex) {
            return "query failed: " + ex.getMessage();
        }
    }

    private static String one(String sql) {
        return scalar(sql);
    }

    private static void exec(String sql) {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (Exception ex) {
            LOG.add("sql failed: " + ex.getMessage());
        }
    }

    /** The inline notes the borrow screen shows when a rule refuses a loan. */
    private static String notes(Component page) {
        List<JLabel> labels = new ArrayList<JLabel>();
        collectLabels(page, labels);
        StringBuilder sb = new StringBuilder();
        for (JLabel label : labels) {
            String text = label.getText() == null ? "" : label.getText().trim();
            if (text.length() > 8 && (text.contains("suspended") || text.contains("copies") || text.contains("loan")
                    || text.contains("cannot") || text.contains("holds") || text.contains("limit"))) {
                if (sb.length() > 0) {
                    sb.append(" | ");
                }
                sb.append(text);
            }
        }
        return sb.length() == 0 ? "(no note)" : sb.toString();
    }

    private static String lastDialogs() {
        if (DIALOGS.isEmpty()) {
            return "(no message)";
        }
        return DIALOGS.toString();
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

    private static void collectLabels(Component root, List<JLabel> out) {
        if (root instanceof JLabel) {
            out.add((JLabel) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collectLabels(child, out);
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

    private static void shoot(String name) throws Exception {
        Robot robot = new Robot();
        Rectangle screen = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        BufferedImage image = robot.createScreenCapture(screen);
        ImageIO.write(image, "png", new File(dir, name));
        Thread.sleep(150);
    }

    private FlowCheck() {
    }
}
