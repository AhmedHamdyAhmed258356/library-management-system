package lms.ui;

import lms.model.Borrowing;
import lms.service.LibraryService;
import lms.service.ServiceException;
import lms.util.Dates;

import javax.swing.JButton;
import java.util.List;

/** The two tracking lists: everything that is out, and the subset that is late. */
public class LoansPanel extends Page {

    public enum Mode { OPEN, OVERDUE }

    private final Mode mode;

    public LoansPanel(MainFrame app, Mode mode) {
        super(app,
                mode == Mode.OVERDUE ? "Overdue loans" : "Current loans",
                mode == Mode.OVERDUE
                        ? "Books whose due date has passed and that have not come back yet."
                        : "Every book that is out at the moment, with its due date and status.",
                mode == Mode.OVERDUE
                        ? new String[]{"#", "Student", "Code", "Book", "Due", "Days late"}
                        : new String[]{"#", "Student", "Code", "Book", "Borrowed", "Due", "Status"},
                mode == Mode.OVERDUE
                        ? new int[]{40, 200, 90, 360, 110, 90}
                        : new int[]{40, 190, 90, 330, 110, 110, 90});
        this.mode = mode;

        JButton refreshStatus = UiKit.secondary("Apply the overdue rule now");
        refreshStatus.addActionListener(e -> {
            try {
                int changed = LibraryService.refreshOverdue();
                refresh();
                setStatus(changed == 0
                        ? "No loan changed status: every open loan is still inside its due date."
                        : changed + " loan(s) moved to Overdue.");
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        JButton giveBack = UiKit.primary("Return the selected book");
        giveBack.addActionListener(e -> returnSelected());

        addToolbar(null, UiKit.row(8, refreshStatus, giveBack));
    }

    private void returnSelected() {
        int id = selectedInt(0);
        if (id < 0) {
            setStatus("Select a loan first.");
            return;
        }
        try {
            Borrowing loan = LibraryService.giveBack(id, app.user);
            refresh();
            setStatus(loan.bookTitle + " is back on the shelf  ·  returned "
                    + Dates.pretty(loan.returnDate) + "  ·  due was " + Dates.pretty(loan.dueDate), Theme.OK);
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }

    @Override
    public void refresh() {
        try {
            List<Borrowing> loans = mode == Mode.OVERDUE
                    ? LibraryService.overdueLoans()
                    : LibraryService.openLoans();
            model.setRowCount(0);
            int worst = 0;
            for (Borrowing b : loans) {
                if (mode == Mode.OVERDUE) {
                    model.addRow(new Object[]{b.id, b.studentName, b.facultyCode, b.bookTitle,
                            Dates.pretty(b.dueDate), b.daysOverdue});
                    worst = Math.max(worst, b.daysOverdue);
                } else {
                    model.addRow(new Object[]{b.id, b.studentName, b.facultyCode, b.bookTitle,
                            Dates.pretty(b.borrowDate), Dates.pretty(b.dueDate), b.status});
                }
            }
            if (mode == Mode.OVERDUE) {
                setStatus(loans.isEmpty()
                        ? "Nothing is overdue."
                        : loans.size() + " loans are late  ·  the oldest is " + worst + " days past its due date");
            } else {
                setStatus(loans.size() + " books are out  ·  loan period "
                        + LibraryService.LOAN_PERIOD_DAYS + " days");
            }
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
