package lms.ui;

import lms.model.User;
import lms.service.AuthService;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/** The sign-in window: the only screen a person sees before the role decides what opens next. */
public class LoginFrame extends JFrame {

    private final JTextField username = UiKit.field(18);
    private final JPasswordField password = new JPasswordField(18);
    private final JLabel error = new JLabel(" ");

    public LoginFrame() {
        super("Library Management System - Sign in");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));
        add(brandPanel());
        add(formPanel());
        setSize(980, 600);
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(signInButton());
    }

    private JButton cachedButton;

    private JButton signInButton() {
        return cachedButton;
    }

    private JPanel brandPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Theme.NAVY);
        panel.setBorder(BorderFactory.createEmptyBorder(58, 46, 46, 46));

        JLabel faculty = new JLabel("BORG EL ARAB TECHNOLOGICAL UNIVERSITY");
        faculty.setFont(Theme.font(Font.BOLD, 10));
        faculty.setForeground(Theme.GOLD);
        faculty.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel name = new JLabel("<html>Library<br>Management<br>System</html>");
        name.setFont(Theme.font(Font.BOLD, 30));
        name.setForeground(Color.WHITE);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel rule = new JLabel(" ");
        rule.setOpaque(true);
        rule.setBackground(Theme.GOLD);
        rule.setMaximumSize(new Dimension(48, 3));
        rule.setPreferredSize(new Dimension(48, 3));

        JLabel tagline = new JLabel("<html>Catalogue, students, borrowing and returns in one "
                + "desktop application built with Java, JDBC and SQLite.</html>");
        tagline.setFont(Theme.font(Font.PLAIN, 13));
        tagline.setForeground(new Color(0xC3D0DD));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel footer = new JLabel("Java Programming  ·  Assignment 2");
        footer.setFont(Theme.font(Font.PLAIN, 11));
        footer.setForeground(new Color(0x8FA3B8));
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(faculty);
        panel.add(Box.createVerticalStrut(22));
        panel.add(name);
        panel.add(Box.createVerticalStrut(18));
        panel.add(rule);
        panel.add(Box.createVerticalStrut(18));
        panel.add(tagline);
        panel.add(Box.createVerticalGlue());
        panel.add(footer);
        return panel;
    }

    private JPanel formPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(Color.WHITE);
        outer.setBorder(BorderFactory.createEmptyBorder(0, 64, 0, 64));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);

        JLabel heading = new JLabel("Staff sign-in");
        heading.setFont(Theme.font(Font.BOLD, 22));
        heading.setForeground(Theme.INK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("Use the account issued to you by the library administrator.");
        sub.setFont(Theme.font(Font.PLAIN, 12));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel team = new JLabel("Plan A  \u00b7  Java Programming  \u00b7  Assignment 2");
        team.setFont(Theme.font(Font.BOLD, 11));
        team.setForeground(Theme.MUTED);
        team.setAlignmentX(Component.LEFT_ALIGNMENT);

        username.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        username.setAlignmentX(Component.LEFT_ALIGNMENT);
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        password.setAlignmentX(Component.LEFT_ALIGNMENT);
        password.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        password.setFont(Theme.font(Font.PLAIN, 13));

        error.setFont(Theme.font(Font.PLAIN, 12));
        error.setForeground(Theme.DANGER);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton signIn = UiKit.primary("Sign in");
        cachedButton = signIn;
        signIn.setAlignmentX(Component.LEFT_ALIGNMENT);
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        signIn.addActionListener(e -> attemptSignIn());

        JLabel hint = new JLabel("<html><span style='color:#64717F'>Demonstration accounts: "
                + "<b>plan-a / Admin@2026</b> (administrator) and "
                + "<b>plan-a-desk / Lib@2026</b> (librarian).</span></html>");
        hint.setFont(Theme.font(Font.PLAIN, 11));
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(heading);
        form.add(Box.createVerticalStrut(6));
        form.add(sub);
        form.add(Box.createVerticalStrut(4));
        form.add(team);
        form.add(Box.createVerticalStrut(22));
        form.add(fieldLabel("Username"));
        form.add(Box.createVerticalStrut(6));
        form.add(username);
        form.add(Box.createVerticalStrut(16));
        form.add(fieldLabel("Password"));
        form.add(Box.createVerticalStrut(6));
        form.add(password);
        form.add(Box.createVerticalStrut(12));
        form.add(error);
        form.add(Box.createVerticalStrut(10));
        form.add(signIn);
        form.add(Box.createVerticalStrut(18));
        form.add(hint);

        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setBackground(Color.WHITE);
        wrapper.add(Box.createVerticalGlue());
        wrapper.add(form);
        wrapper.add(Box.createVerticalGlue());

        outer.add(wrapper, BorderLayout.CENTER);
        return outer;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 11));
        label.setForeground(Theme.MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void attemptSignIn() {
        try {
            User user = AuthService.authenticate(username.getText(), password.getPassword());
            // The overdue rule is applied at sign-in so the desk always sees a current status.
            LibraryService.refreshOverdue();
            MainFrame frame = new MainFrame(user);
            frame.setVisible(true);
            dispose();
        } catch (ServiceException ex) {
            error.setText(ex.getMessage());
            password.setText("");
        }
    }

    /** Used by the demo capture tool. */
    public void fill(String user, String pass) {
        username.setText(user);
        password.setText(pass);
        SwingUtilities.invokeLater(this::attemptSignIn);
    }
}
