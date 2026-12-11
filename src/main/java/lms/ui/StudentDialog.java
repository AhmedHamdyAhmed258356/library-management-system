package lms.ui;

import lms.model.Student;
import lms.util.Dates;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Register a student or correct an existing record. */
public class StudentDialog extends JDialog {

    public interface Saver {
        String save(Student student);
    }

    private final JTextField code = UiKit.field(20);
    private final JTextField name = UiKit.field(20);
    private final JTextField email = UiKit.field(20);
    private final JTextField phone = UiKit.field(20);
    private final JComboBox<String> status = new JComboBox<>(new String[]{"Active", "Suspended"});
    private final JLabel message = new JLabel(" ");
    private final Student student;
    private final Saver saver;

    public StudentDialog(JFrame owner, Student existing, Saver saver) {
        super(owner, existing == null ? "Register a student" : "Edit student", true);
        this.student = existing == null ? new Student() : existing;
        this.saver = saver;
        UiKit.flatten(status);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(24, 26, 18, 26));

        JLabel heading = new JLabel(existing == null ? "New student record" : "Edit student record");
        heading.setFont(Theme.font(Font.BOLD, 17));
        heading.setForeground(Theme.INK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(heading);
        form.add(Box.createVerticalStrut(4));
        JLabel sub = new JLabel("The faculty code identifies the student at the desk and is unique.");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(sub);
        form.add(Box.createVerticalStrut(18));

        addField(form, "Faculty code", code);
        addField(form, "Full name", name);
        addField(form, "E-mail", email);
        addField(form, "Phone", phone);
        addField(form, "Status", status);

        message.setFont(Theme.font(Font.PLAIN, 11));
        message.setForeground(Theme.DANGER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(message);

        if (existing != null) {
            code.setText(existing.facultyCode);
            name.setText(existing.fullName);
            email.setText(existing.email);
            phone.setText(existing.phone);
            status.setSelectedItem(existing.status);
        }

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setBackground(Color.WHITE);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));
        JButton cancel = UiKit.secondary("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton save = UiKit.primary("Save student");
        save.addActionListener(e -> onSave());
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(save);

        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(450, 590);
        setLocationRelativeTo(owner);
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

    private void onSave() {
        student.facultyCode = code.getText().trim();
        student.fullName = name.getText().trim();
        student.email = email.getText().trim();
        student.phone = phone.getText().trim();
        student.status = (String) status.getSelectedItem();
        if (student.registeredOn == null) {
            student.registeredOn = Dates.today();
        }
        String error = saver.save(student);
        if (error == null) {
            dispose();
        } else {
            message.setText(error);
        }
    }
}
