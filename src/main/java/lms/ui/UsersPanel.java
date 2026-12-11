package lms.ui;

import lms.model.User;
import lms.service.AuthService;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.util.List;

/** Staff accounts. Only an administrator can open this screen, and accounts are disabled rather than deleted. */
public class UsersPanel extends Page {

    public UsersPanel(MainFrame app) {
        super(app, "Staff accounts",
                "Administrators manage the catalogue and the accounts; librarians run the desk.",
                new String[]{"#", "Username", "Full name", "Role", "Status", "Created"},
                new int[]{40, 140, 220, 130, 90, 110});

        JButton add = UiKit.primary("Add staff account");
        add.addActionListener(e -> {
            new StaffDialog(app).setVisible(true);
            refresh();
        });
        JButton toggle = UiKit.secondary("Enable / disable");
        toggle.addActionListener(e -> {
            int id = selectedInt(0);
            if (id < 0) {
                setStatus("Select an account first.");
                return;
            }
            boolean active = "Active".equals(selectedValue(4));
            try {
                AuthService.setActive(app.user, id, !active);
                refresh();
                setStatus("Account " + selectedValue(1) + (active ? " disabled." : " enabled."));
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        JButton reset = UiKit.secondary("Reset password");
        reset.addActionListener(e -> {
            int id = selectedInt(0);
            if (id < 0) {
                setStatus("Select an account first.");
                return;
            }
            JPasswordField field = new JPasswordField(18);
            JPanel panel = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
            panel.add(new JLabel("New password for " + selectedValue(1) + " (at least 8 characters):"));
            panel.add(field);
            int answer = JOptionPane.showConfirmDialog(this, panel, "Reset password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                AuthService.resetPassword(app.user, id, field.getPassword());
                setStatus("Password changed. Only the hash is stored.");
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });

        JButton rename = UiKit.secondary("Edit");
        rename.addActionListener(e -> {
            if (!requireRow("Edit")) {
                return;
            }
            int id = selectedInt(0);
            JTextField name = UiKit.field(18);
            name.setText(String.valueOf(selectedValue(2)));
            javax.swing.JComboBox<String> role = new javax.swing.JComboBox<>(
                    new String[]{"Librarian", "Administrator"});
            role.setSelectedItem(String.valueOf(selectedValue(3)));
            UiKit.flatten(role);
            JPanel form = new JPanel(new java.awt.GridLayout(0, 1, 0, 6));
            form.add(new JLabel("Full name"));
            form.add(name);
            form.add(new JLabel("Role"));
            form.add(role);
            int answer = JOptionPane.showConfirmDialog(this, form, "Edit the account "
                    + selectedValue(1), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                AuthService.updateStaff(app.user, id, name.getText(), String.valueOf(role.getSelectedItem()));
                refresh();
                setStatus("Account " + selectedValue(1) + " saved.", Theme.OK);
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        JButton remove = UiKit.danger("Delete account");
        remove.addActionListener(e -> {
            if (!requireRow("Delete account")) {
                return;
            }
            int id = selectedInt(0);
            String username = String.valueOf(selectedValue(1));
            int answer = JOptionPane.showConfirmDialog(this, "Delete the account " + username + "?",
                    "Delete account", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                AuthService.deleteStaff(app.user, id);
                refresh();
                setStatus("Account " + username + " was deleted.", Theme.OK);
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });

        addToolbar(null, UiKit.row(8, add, rename, toggle, reset, remove));
    }

    @Override
    public void refresh() {
        try {
            List<User> staff = LibraryService.staff();
            model.setRowCount(0);
            for (User u : staff) {
                model.addRow(new Object[]{u.id, u.username, u.fullName, u.role,
                        u.active ? "Active" : "Disabled", u.createdOn});
            }
            setStatus(staff.size() + " staff accounts  ·  passwords are stored only as salted PBKDF2 hashes");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
