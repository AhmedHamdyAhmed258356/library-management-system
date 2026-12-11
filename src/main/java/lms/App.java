package lms;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.db.SeedData;
import lms.ui.LoginFrame;
import lms.ui.Theme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point.
 *
 * Starting the application prepares the SQLite file, applies the schema and
 * loads the sample data on the very first run, so the first screen a person
 * sees is a full catalogue rather than an empty database.
 */
public final class App {

    public static void main(String[] args) {
        try {
            Database.init(System.getProperty("lms.db", "data/library.db"));
            SchemaBootstrap.ensureSchema();
            if (!SeedData.isSeeded()) {
                SeedData.seed();
            }
            if (Boolean.getBoolean("lms.seedOnly")) {
                System.out.println("Database ready at " + Database.url());
                return;
            }
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default look and feel is used; the custom theme still applies.
            }
            Theme.install();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        } catch (Exception ex) {
            // A readable message instead of a stack trace on the console.
            System.err.println("The application could not start: " + ex.getMessage());
        }
    }

    private App() { }
}
