package lms.ui;

import lms.service.AuthService;
import lms.service.ServiceException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Creates a staff account. The password is hashed before it reaches the database. */
public class StaffDialog extends JDialog {

    private final JTextField username = UiKit.field(20);
    private final JTextField fullName = UiKit.field(20);
    private final JComboBox<String> role = new JComboBox<>(new String[]{"Librarian", "Administrator"});
    private final JPasswordField password = new JPasswordField(20);
    private final JCheckBox active = new JCheckBox("Account is active");
    private final JLabel message = new JLabel(" ");

    public StaffDialog(MainFrame app) {
        super(app, "Add a staff account", true);
        UiKit.flatten(role);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(24, 26, 18, 26));

        JLabel heading = new JLabel("New staff account");
        heading.setFont(Theme.font(Font.BOLD, 17));
        heading.setForeground(Theme.INK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(heading);
        form.add(Box.createVerticalStrut(4));
        JLabel sub = new JLabel("The role decides which menus the account can open.");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(sub);
        form.add(Box.createVerticalStrut(18));

        addField(form, "Username", username);
        addField(form, "Full name", fullName);
        addField(form, "Role", role);
        addField(form, "Password (at least 8 characters)", password);
        active.setSelected(true);
        active.setOpaque(false);
        active.setFont(Theme.font(Font.PLAIN, 12));
        active.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(active);

        message.setFont(Theme.font(Font.PLAIN, 11));
        message.setForeground(Theme.DANGER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(message);

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setBackground(Color.WHITE);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));
        JButton cancel = UiKit.secondary("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton save = UiKit.primary("Create account");
        save.addActionListener(e -> {
            try {
                AuthService.createStaff(app.user, username.getText(), fullName.getText(),
                        (String) role.getSelectedItem(), password.getPassword(), active.isSelected());
                dispose();
            } catch (ServiceException ex) {
                message.setText(ex.getMessage());
            }
        });
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(save);

        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(450, 560);
        setLocationRelativeTo(app);
        getRootPane().setDefaultButton(save);
    }

    private void addField(JPanel form, String label, Component field) {
        JLabel caption = new JLabel(label.toUpperCase());
        caption.setFont(Theme.font(Font.BOLD, 10));
        caption.setForeground(Theme.MUTED);
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(caption);
        form.add(Box.createVerticalStrut(5));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        if (field instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) field).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        if (field instanceof JTextField) {
            ((JTextField) field).setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.LINE, 1, true),
                    BorderFactory.createEmptyBorder(6, 9, 6, 9)));
        }
        form.add(field);
        form.add(Box.createVerticalStrut(12));
    }
}
