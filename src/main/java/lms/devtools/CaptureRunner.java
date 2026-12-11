package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.db.SeedData;
import lms.model.User;
import lms.service.AuthService;
import lms.service.LibraryService;
import lms.ui.BookDialog;
import lms.ui.CirculationPanel;
import lms.ui.LoginFrame;
import lms.ui.MainFrame;
import lms.ui.Theme;

import javax.imageio.ImageIO;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import java.awt.Dialog;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.Window;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Development helper, not part of the library workflow.
 *
 * It starts the real application, walks through the screens the demonstration
 * uses, and saves a screenshot of each one. The images in the report were made
 * with this class, so every picture shows the application as it actually runs.
 */
public final class CaptureRunner {

    private static String dir = "screenshots";

    public static void main(String[] args) throws Exception {
        dir = System.getProperty("shots.dir", "screenshots");
        Files.createDirectories(Paths.get(dir));
        Database.init(System.getProperty("lms.db", "data/demo.db"));
        SchemaBootstrap.ensureSchema();
        if (!SeedData.isSeeded()) {
            SeedData.seed();
        }
        Theme.install();
        LibraryService.refreshOverdue();

        final LoginFrame[] loginHolder = new LoginFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            loginHolder[0] = new LoginFrame();
            loginHolder[0].setVisible(true);
        });
        pause(1600);
        shootWindow(loginHolder[0], "01-sign-in.png");
        SwingUtilities.invokeAndWait(() -> loginHolder[0].dispose());

        User admin = AuthService.authenticate("plan-a", "Admin@2026".toCharArray());
        final MainFrame[] frameHolder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            frameHolder[0] = new MainFrame(admin);
            frameHolder[0].setLocation(0, 0);
            frameHolder[0].setVisible(true);
        });
        MainFrame frame = frameHolder[0];
        pause(1700);
        shootWindow(frame, "02-dashboard.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        pause(1000);
        shootWindow(frame, "03-catalogue.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("circulation"));
        pause(1000);
        shootWindow(frame, "04-borrow-and-return.png");

        final CirculationPanel circulation = (CirculationPanel) frame.page("circulation");
        SwingUtilities.invokeAndWait(() -> {
            circulation.demoFindStudent("2420002");
            circulation.demoFindBook("Effective Java");
        });
        pause(900);
        shootWindow(frame, "05-student-and-book-chosen.png");

        SwingUtilities.invokeLater(circulation::demoRecordLoan);
        pause(1600);
        shootScreen("06-loan-recorded.png");
        closeDialogs();
        pause(900);
        shootWindow(frame, "07-current-loans.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("overdue"));
        pause(1000);
        shootWindow(frame, "08-overdue.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("students"));
        pause(900);
        shootWindow(frame, "09-students.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("catalogue"));
        pause(700);
        final BookDialog[] dialogHolder = new BookDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                dialogHolder[0] = new BookDialog(frame, null, LibraryService.authors(),
                        LibraryService.categories(), book -> null);
                dialogHolder[0].setModalityType(Dialog.ModalityType.MODELESS);
                dialogHolder[0].setLocationRelativeTo(frame);
                dialogHolder[0].setVisible(true);
            } catch (Exception ex) {
                System.err.println(ex.getMessage());
            }
        });
        pause(1100);
        shootScreen("10-add-book.png");
        SwingUtilities.invokeAndWait(() -> dialogHolder[0].dispose());

        SwingUtilities.invokeAndWait(() -> frame.showCard("circulation"));
        pause(700);
        SwingUtilities.invokeAndWait(() -> {
            circulation.demoFindStudent("2420004");
            circulation.demoFindBook("Calculus");
        });
        pause(700);
        SwingUtilities.invokeLater(circulation::demoRecordLoan);
        pause(1600);
        shootScreen("11-borrow-blocked.png");
        closeDialogs();
        pause(600);

        SwingUtilities.invokeAndWait(() -> frame.showCard("staff"));
        pause(900);
        shootWindow(frame, "12-staff-accounts.png");

        SwingUtilities.invokeAndWait(() -> frame.showCard("circulation"));
        pause(700);
        SwingUtilities.invokeAndWait(() -> circulation.demoFindStudent("2420002"));
        pause(900);
        SwingUtilities.invokeAndWait(() -> circulation.demoReturnLoanOfStudent("2420002"));
        pause(1600);
        shootScreen("13-after-return.png");

        SwingUtilities.invokeAndWait(() -> frame.dispose());
        System.out.println("Screenshots written to " + new File(dir).getAbsolutePath());
        System.exit(0);
    }

    private static void shootWindow(Window window, String name) throws Exception {
        shoot(window.getBounds(), name);
    }

    private static void shootScreen(String name) throws Exception {
        shoot(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()), name);
    }

    private static void shoot(Rectangle area, String name) throws Exception {
        Robot robot = new Robot();
        robot.setAutoDelay(60);
        ImageIO.write(robot.createScreenCapture(area), "png", new File(dir, name));
        System.out.println("  " + name + "  " + area.width + "x" + area.height);
    }

    private static void closeDialogs() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Window window : Window.getWindows()) {
                if (window instanceof JDialog && window.isVisible()) {
                    window.dispose();
                }
            }
        });
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private CaptureRunner() { }
}
