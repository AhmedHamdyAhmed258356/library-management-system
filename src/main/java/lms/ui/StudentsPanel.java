package lms.ui;

import lms.model.Student;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import java.util.List;

/** Registered borrowers, searched by faculty code or name. */
public class StudentsPanel extends Page {

    private final JTextField search = UiKit.field(24);

    public StudentsPanel(MainFrame app) {
        super(app, "Students",
                "Every registered borrower. A suspended student cannot take a book out.",
                new String[]{"Faculty code", "Full name", "E-mail", "Phone", "Status", "Registered"},
                new int[]{110, 210, 240, 130, 90, 100});

        search.setToolTipText("Search by faculty code or name");
        JButton find = UiKit.primary("Search");
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());

        JButton add = UiKit.primary("Register student");
        add.addActionListener(e -> edit(null));
        JButton change = UiKit.secondary("Edit");
        change.addActionListener(e -> {
            if (!requireRow("Edit")) {
                return;
            }
            edit(current(String.valueOf(selectedValue(0))));
        });
        JButton toggle = UiKit.secondary("Suspend / Activate");
        toggle.addActionListener(e -> {
            if (!requireRow("Suspend / Activate")) {
                return;
            }
            Student student = current(String.valueOf(selectedValue(0)));
            if (student == null) {
                return;
            }
            boolean wasActive = student.isActive();
            try {
                LibraryService.setStudentStatus(student.id, wasActive ? "Suspended" : "Active");
                refresh();
                setStatus(student.fullName + (wasActive ? " is now suspended." : " is active again."));
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });

        JButton remove = UiKit.danger("Delete");
        remove.addActionListener(e -> {
            if (!requireRow("Delete")) {
                return;
            }
            Student student = current(String.valueOf(selectedValue(0)));
            if (student == null) {
                return;
            }
            int answer = JOptionPane.showConfirmDialog(this, "Remove " + student.fullName
                    + " from the register?", "Remove student", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                LibraryService.deleteStudent(student.id);
                refresh();
                setStatus(student.fullName + " was removed from the register.", Theme.OK);
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });

        addToolbar(UiKit.row(8, search, find), UiKit.row(8, add, change, toggle, remove));
    }

    private Student current(String facultyCode) {
        try {
            return LibraryService.studentByFacultyCode(facultyCode);
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
            return null;
        }
    }

    private void edit(Student existing) {
        StudentDialog dialog = new StudentDialog(app, existing, student -> {
            try {
                LibraryService.saveStudent(student, existing == null);
                return null;
            } catch (ServiceException ex) {
                return ex.getMessage();
            }
        });
        dialog.setVisible(true);
        refresh();
    }

    @Override
    public void refresh() {
        try {
            List<Student> students = LibraryService.students(search.getText());
            model.setRowCount(0);
            for (Student s : students) {
                model.addRow(new Object[]{s.facultyCode, s.fullName,
                        s.email == null ? "-" : s.email,
                        s.phone == null ? "-" : s.phone,
                        s.status, s.registeredOn});
            }
            long suspended = 0;
            for (Student s : students) {
                if (!s.isActive()) {
                    suspended++;
                }
            }
            setStatus(students.size() + " students registered  ·  " + suspended + " suspended");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
