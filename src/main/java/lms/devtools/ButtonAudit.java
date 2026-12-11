package lms.devtools;

import lms.model.User;
import lms.service.AuthService;
import lms.ui.MainFrame;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.Toolkit;
import java.awt.Window;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Clicks every button on every screen and records what actually happened: which
 * dialogs opened, which exceptions were thrown, what the status line said, and how
 * the row counts in the database moved. Used to prove the repair pass, not to
 * replace it: it is a diagnostic tool and ships with the project.
 *
 * Run: java -Dlms.db=data/audit.db -cp "build/classes:lib/*" lms.devtools.ButtonAudit
 */
public final class ButtonAudit {

    private static final List<String> DIALOGS = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> ERRORS = Collections.synchronizedList(new ArrayList<String>());
    private static final List<String> OUT = Collections.synchronizedList(new ArrayList<String>());
    private static final Set<Window> SEEN = Collections.synchronizedSet(new HashSet<Window>());

    /** What the watcher should do with the next window it has not seen yet. */
    private static volatile String mode = "dismiss";

    private static MainFrame frame;

    public static void main(String[] args) throws Exception {
        lms.db.Database.init(System.getProperty("lms.db", "data/library.db"));
        lms.db.SchemaBootstrap.ensureSchema();
        Thread.setDefaultUncaughtExceptionHandler((t, e) ->
                ERRORS.add("uncaught on " + t.getName() + ": " + describe(e)));
        Toolkit.getDefaultToolkit().getSystemEventQueue().push(new EventQueue() {
            @Override
            protected void dispatchEvent(AWTEvent event) {
                try {
                    super.dispatchEvent(event);
                } catch (RuntimeException ex) {
                    ERRORS.add("on the event thread: " + describe(ex));
                }
            }
        });
        Thread watcher = new Thread(ButtonAudit::watch, "dialog-watcher");
        watcher.setDaemon(true);
        watcher.start();

        User admin = AuthService.authenticate("plan-a", "Admin@2026".toCharArray());
        SwingUtilities.invokeAndWait(() -> {
            frame = new MainFrame(admin);
            frame.setLocation(0, 0);
            frame.setVisible(true);
        });
        Thread.sleep(1600);

        audit("catalogue", "Books");
        audit("authors", "Authors");
        audit("categories", "Categories");
        audit("students", "Students");
        audit("circulation", "Borrow and return");
        audit("loans", "Current loans");
        audit("overdue", "Overdue");
        audit("staff", "Staff accounts");

        editEndToEnd();
        deleteEndToEnd();
        addThenDeleteEndToEnd();

        System.out.println("---- BUTTON AUDIT ----");
        for (String line : OUT) {
            System.out.println(line);
        }
        System.out.println("---- END ----");
        System.exit(0);
    }

    // ------------------------------------------------------------------ the sweep

    private static void audit(String key, String label) throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard(key));
        Thread.sleep(500);
        JComponent page = frame.page(key);
        List<JButton> buttons = new ArrayList<JButton>();
        collect(page, buttons);
        for (JButton button : buttons) {
            String text = button.getText() == null ? "" : button.getText().trim();
            if (text.isEmpty() || "Sign out".equals(text) || !button.isEnabled()) {
                continue;
            }
            DIALOGS.clear();
            ERRORS.clear();
            mode = modeFor(text);
            if (needsRow(text)) {
                selectFirstRow(page);
            }
            String before = counts();
            String statusBefore = statusOf(page);
            JButton target = button;
            SwingUtilities.invokeLater(target::doClick);
            Thread.sleep(1100);
            String statusAfter = statusOf(page);
            OUT.add(String.format("%-17s | %-26s | %s | dialogs: %s | errors: %s | status: %s -> %s | rows %s -> %s",
                    label, text, mode, join(DIALOGS), join(ERRORS), trim(statusBefore), trim(statusAfter),
                    before, counts()));
            closeDialogs();
            Thread.sleep(250);
        }
    }

    private static String modeFor(String text) {
        if ("Delete".equals(text)) {
            return "yes";
        }
        if ("Edit".equals(text) || "Rename".equals(text)) {
            return "cancel";
        }
        return "dismiss";
    }

    private static boolean needsRow(String text) {
        return "Edit".equals(text) || "Delete".equals(text) || "Rename".equals(text)
                || "Suspend / Activate".equals(text) || "Enable / disable".equals(text)
                || "Reset password".equals(text) || "Return the selected book".equals(text);
    }

    // ---------------------------------------------------- real edit and real delete

    private static void editEndToEnd() throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(500);
        JComponent page = frame.page("catalogue");
        selectFirstRow(page);
        String titleBefore = cell(page, 2);
        String rowsBefore = counts();
        DIALOGS.clear();
        ERRORS.clear();
        mode = "edit-save";
        JButton edit = find(page, "Edit");
        SwingUtilities.invokeLater(edit::doClick);
        Thread.sleep(1600);
        OUT.add("EDIT  end to end | row 1 title before: " + titleBefore + " | row 1 title after: " + cell(page, 2)
                + " | dialogs: " + join(DIALOGS) + " | errors: " + join(ERRORS)
                + " | rows " + rowsBefore + " -> " + counts());
        closeDialogs();
    }

    private static void deleteEndToEnd() throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(500);
        JComponent page = frame.page("catalogue");
        selectFirstRow(page);
        String titleBefore = cell(page, 2);
        String rowsBefore = counts();
        DIALOGS.clear();
        ERRORS.clear();
        mode = "yes";
        JButton delete = find(page, "Delete");
        SwingUtilities.invokeLater(delete::doClick);
        Thread.sleep(1600);
        OUT.add("DELETE end to end | row 1 title before: " + titleBefore + " | rows " + rowsBefore + " -> " + counts()
                + " | dialogs: " + join(DIALOGS) + " | errors: " + join(ERRORS));
        closeDialogs();
    }

    /** Adds a book through the screen and deletes it again, so a delete that really lands is proven. */
    private static void addThenDeleteEndToEnd() throws Exception {
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(500);
        JComponent page = frame.page("catalogue");
        String before = counts();
        DIALOGS.clear();
        ERRORS.clear();
        mode = "add-save";
        JButton add = find(page, "Add book");
        SwingUtilities.invokeLater(add::doClick);
        Thread.sleep(1800);
        String afterAdd = counts();
        String addedTitle = cellMatching(page, "Audit");
        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        Thread.sleep(400);
        selectRowMatching(page, "Audit");
        mode = "yes";
        JButton delete = find(page, "Delete");
        SwingUtilities.invokeLater(delete::doClick);
        Thread.sleep(1600);
        OUT.add("ADD then DELETE end to end | rows " + before + " -> after add " + afterAdd
                + " -> after delete " + counts() + " | added row was: " + addedTitle
                + " | still listed: " + (cellMatching(page, "Audit") != null)
                + " | dialogs: " + join(DIALOGS) + " | errors: " + join(ERRORS));
        closeDialogs();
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
        Thread.sleep(200);
    }

    private static String cellMatching(Component page, String needle) {
        JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] == null) {
            return null;
        }
        for (int i = 0; i < holder[0].getRowCount(); i++) {
            for (int c = 0; c < holder[0].getColumnCount(); c++) {
                Object value = holder[0].getValueAt(i, c);
                if (value != null && value.toString().contains(needle)) {
                    return value.toString();
                }
            }
        }
        return null;
    }

    // --------------------------------------------------------------- dialog watcher

    private static void watch() {
        while (true) {
            Window[] windows = Window.getWindows();
            for (Window w : windows) {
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
        String title = dialog.getTitle() == null ? "" : dialog.getTitle();
        String message = pane == null ? "" : String.valueOf(pane.getMessage()).replace('\n', ' ');
        DIALOGS.add("[" + title + "]" + (message.isEmpty() ? "" : " " + message));
        if (pane != null) {
            SwingUtilities.invokeLater(() -> answer(pane));
        } else if ("add-save".equals(mode)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                if (fields.size() >= 4) {
                    fields.get(0).setText("978-0-00-000001-9");
                    fields.get(1).setText("Audit copy of a new title");
                    fields.get(2).setText("2026");
                    fields.get(3).setText("2");
                }
                click(dialog, "Save book");
            });
        } else if ("edit-save".equals(mode)) {
            SwingUtilities.invokeLater(() -> {
                List<JTextField> fields = new ArrayList<JTextField>();
                collectFields(dialog, fields);
                if (fields.size() >= 2) {
                    fields.get(1).setText(fields.get(1).getText() + " (edited)");
                }
                click(dialog, "Save book");
            });
        } else {
            SwingUtilities.invokeLater(() -> click(dialog, "Cancel"));
        }
    }

    private static void answer(JOptionPane pane) {
        Object[] options = pane.getOptions();
        if (options == null || options.length == 0) {
            pane.setValue(JOptionPane.OK_OPTION);
            Window w = SwingUtilities.getWindowAncestor(pane);
            if (w != null) {
                w.setVisible(false);
            }
            return;
        }
        Object pick = options[0];
        for (Object option : options) {
            String label = String.valueOf(option);
            if ("Yes".equalsIgnoreCase(label) || "OK".equalsIgnoreCase(label)) {
                pick = option;
                break;
            }
        }
        pane.setValue(pick);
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

    private static void closeDialogs() {
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog && w.isVisible()) {
                SwingUtilities.invokeLater(() -> {
                    click((Container) w, "Cancel");
                    w.setVisible(false);
                    w.dispose();
                });
            }
        }
        try {
            Thread.sleep(250);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    // ------------------------------------------------------------------- plumbing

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
        if (root instanceof JTextField) {
            out.add((JTextField) root);
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                collectFields(child, out);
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

    private static JButton find(Component page, String label) {
        List<JButton> buttons = new ArrayList<JButton>();
        collect(page, buttons);
        for (JButton button : buttons) {
            if (label.equals(button.getText() == null ? "" : button.getText().trim())) {
                return button;
            }
        }
        throw new IllegalStateException("No button labelled " + label);
    }

    private static void selectFirstRow(Component page) throws Exception {
        final JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] != null && holder[0].getRowCount() > 0) {
            final JTable table = holder[0];
            SwingUtilities.invokeAndWait(() -> {
                if (table.getRowCount() > 0) {
                    table.setRowSelectionInterval(0, 0);
                }
            });
            Thread.sleep(150);
        }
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

    private static String cell(Component page, int column) {
        JTable[] holder = new JTable[1];
        findTable(page, holder);
        if (holder[0] == null || holder[0].getRowCount() == 0) {
            return "-";
        }
        Object value = holder[0].getValueAt(0, column);
        return value == null ? "null" : value.toString();
    }

    private static String statusOf(Component page) {
        try {
            Field field = null;
            Class<?> type = page.getClass();
            while (type != null && field == null) {
                try {
                    field = type.getDeclaredField("status");
                } catch (NoSuchFieldException ex) {
                    type = type.getSuperclass();
                }
            }
            if (field == null) {
                return "(no status line)";
            }
            field.setAccessible(true);
            Object value = field.get(page);
            return value instanceof javax.swing.JLabel ? ((javax.swing.JLabel) value).getText()
                    : String.valueOf(value);
        } catch (Exception ex) {
            return "(status not readable)";
        }
    }

    private static String counts() {
        String sql = "SELECT (SELECT count(*) FROM books), (SELECT count(*) FROM authors),"
                + " (SELECT count(*) FROM categories), (SELECT count(*) FROM students),"
                + " (SELECT count(*) FROM users), (SELECT count(*) FROM borrowings)";
        try (Connection c = lms.db.Database.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1) + "/" + rs.getInt(2) + "/" + rs.getInt(3) + "/" + rs.getInt(4)
                        + "/" + rs.getInt(5) + "/" + rs.getInt(6);
            }
        } catch (Exception ex) {
            return "counts failed: " + ex.getMessage();
        }
        return "?";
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

    private static String trim(String text) {
        if (text == null) {
            return "";
        }
        String clean = text.replace('\n', ' ').trim();
        return clean.length() > 70 ? clean.substring(0, 70) + "..." : clean;
    }

    private static String describe(Throwable t) {
        String message = t.getMessage();
        return t.getClass().getSimpleName() + (message == null ? "" : ": " + message.replace('\n', ' '));
    }

    private ButtonAudit() {
    }
}
