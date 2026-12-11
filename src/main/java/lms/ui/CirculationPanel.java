package lms.ui;

import lms.model.Book;
import lms.model.Borrowing;
import lms.model.Student;
import lms.service.LibraryService;
import lms.service.ServiceException;
import lms.util.Dates;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * The desk screen: find the student, find the book, record the loan, and take
 * a book back from the list underneath. Every rule is applied by the service
 * layer, so the message here is the rule's own explanation.
 */
public class CirculationPanel extends JPanel implements Refreshable {

    private final MainFrame app;

    private final JTextField studentCode = UiKit.field(14);
    private final JLabel studentName = new JLabel("No student selected");
    private final JLabel studentMeta = new JLabel(" ");
    private final JLabel studentNote = new JLabel(" ");

    private final JTextField bookQuery = UiKit.field(16);
    private final JLabel bookTitle = new JLabel("No book selected");
    private final JLabel bookMeta = new JLabel(" ");
    private final JLabel bookNote = new JLabel(" ");

    private final JLabel status = new JLabel(" ");
    private final JLabel actionNote = new JLabel(" ");
    private final JButton recordLoan = UiKit.primary("Record loan");

    private final javax.swing.table.DefaultTableModel model;
    private final javax.swing.JTable table;

    private Student student;
    private Book book;

    public CirculationPanel(MainFrame app) {
        this.app = app;
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel heading = UiKit.header("Borrow and return",
                "A loan is recorded only when the student is active and a copy is on the shelf.");
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(heading);
        head.add(Box.createVerticalStrut(16));
        JPanel cardRow = cards();
        cardRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(cardRow);
        head.add(Box.createVerticalStrut(14));
        JPanel actionRow = actions();
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(actionRow);
        head.add(Box.createVerticalStrut(18));
        JLabel section = sectionTitle("Books currently out");
        head.add(section);
        head.add(Box.createVerticalStrut(8));

        model = UiKit.model(new String[]{"#", "Student", "Code", "Book", "Due", "Status"});
        table = UiKit.table(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(90);
        table.getColumnModel().getColumn(3).setPreferredWidth(340);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(90);

        status.setFont(Theme.font(Font.PLAIN, 11));
        status.setForeground(Theme.MUTED);

        add(head, BorderLayout.NORTH);
        add(UiKit.scroll(table), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.INK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel cards() {
        JPanel row = new JPanel(new GridLayout(1, 2, 18, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 150));
        row.add(studentCard());
        row.add(bookCard());
        return row;
    }

    private JPanel studentCard() {
        JPanel card = UiKit.card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel step = UiKit.caption("Step 1  ·  Student");
        step.setAlignmentX(Component.LEFT_ALIGNMENT);
        studentName.setFont(Theme.font(Font.BOLD, 15));
        studentName.setForeground(Theme.INK);
        studentName.setAlignmentX(Component.LEFT_ALIGNMENT);
        studentMeta.setFont(Theme.font(Font.PLAIN, 12));
        studentMeta.setForeground(Theme.MUTED);
        studentMeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        studentNote.setFont(Theme.font(Font.PLAIN, 11));
        studentNote.setForeground(Theme.DANGER);
        studentNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton find = UiKit.secondary("Find");
        find.addActionListener(e -> findStudent());
        studentCode.addActionListener(e -> findStudent());
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.add(studentCode);
        searchRow.add(find);

        card.add(step);
        card.add(Box.createVerticalStrut(10));
        card.add(searchRow);
        card.add(Box.createVerticalStrut(12));
        card.add(studentName);
        card.add(Box.createVerticalStrut(4));
        card.add(studentMeta);
        card.add(Box.createVerticalStrut(4));
        card.add(studentNote);
        return card;
    }

    private JPanel bookCard() {
        JPanel card = UiKit.card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel step = UiKit.caption("Step 2  ·  Book");
        step.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookTitle.setFont(Theme.font(Font.BOLD, 15));
        bookTitle.setForeground(Theme.INK);
        bookTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookMeta.setFont(Theme.font(Font.PLAIN, 12));
        bookMeta.setForeground(Theme.MUTED);
        bookMeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        bookNote.setFont(Theme.font(Font.PLAIN, 11));
        bookNote.setForeground(Theme.DANGER);
        bookNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton find = UiKit.secondary("Find");
        find.addActionListener(e -> findBook());
        bookQuery.addActionListener(e -> findBook());
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.add(bookQuery);
        searchRow.add(find);

        card.add(step);
        card.add(Box.createVerticalStrut(10));
        card.add(searchRow);
        card.add(Box.createVerticalStrut(12));
        card.add(bookTitle);
        card.add(Box.createVerticalStrut(4));
        card.add(bookMeta);
        card.add(Box.createVerticalStrut(4));
        card.add(bookNote);
        return card;
    }

    private JPanel actions() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setOpaque(false);
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        recordLoan.addActionListener(e -> recordLoan());
        JButton clear = UiKit.secondary("Clear");
        clear.addActionListener(e -> clearSelection());
        actionNote.setFont(Theme.font(Font.BOLD, 12));
        actionNote.setForeground(Theme.OK);
        left.add(recordLoan);
        left.add(clear);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        JButton giveBack = UiKit.secondary("Return the selected book");
        giveBack.addActionListener(e -> returnSelected());
        JButton refresh = UiKit.secondary("Refresh");
        refresh.addActionListener(e -> refresh());
        right.add(giveBack);
        right.add(refresh);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        wrapper.add(row, BorderLayout.NORTH);
        wrapper.add(actionNote, BorderLayout.SOUTH);
        return wrapper;
    }

    // ------------------------------------------------------------------ logic

    private void findStudent() {
        studentNote.setText(" ");
        String code = studentCode.getText().trim();
        if (code.isEmpty()) {
            studentNote.setText("Type the faculty code first.");
            return;
        }
        try {
            Student found = LibraryService.studentByFacultyCode(code);
            if (found == null) {
                student = null;
                studentName.setText("No student selected");
                studentMeta.setText(" ");
                studentNote.setText("No student is registered with the code " + code + ".");
                return;
            }
            student = found;
            studentName.setText(found.fullName);
            int open = 0;
            for (Borrowing borrowing : LibraryService.loansOfStudent(found.id)) {
                if (borrowing.returnDate == null) {
                    open++;
                }
            }
            studentMeta.setText(found.facultyCode + "  ·  " + found.status + "  ·  " + open
                    + (open == 1 ? " book on loan" : " books on loan"));
            if (!found.isActive()) {
                studentNote.setText("This student is suspended and cannot borrow.");
            }
        } catch (ServiceException ex) {
            studentNote.setText(ex.getMessage());
        }
    }

    private void findBook() {
        bookNote.setText(" ");
        String query = bookQuery.getText().trim();
        if (query.isEmpty()) {
            bookNote.setText("Type a title, ISBN or author first.");
            return;
        }
        try {
            List<Book> matches = LibraryService.books(query);
            if (matches.isEmpty()) {
                book = null;
                bookTitle.setText("No book selected");
                bookMeta.setText(" ");
                bookNote.setText("Nothing in the catalogue matches \"" + query + "\".");
                return;
            }
            Book chosen = matches.get(0);
            if (matches.size() > 1) {
                Object[] options = new Object[matches.size()];
                for (int i = 0; i < matches.size(); i++) {
                    options[i] = matches.get(i).title + "  (" + matches.get(i).isbn + ")";
                }
                Object picked = JOptionPane.showInputDialog(this,
                        matches.size() + " titles match. Choose one:", "Choose a book",
                        JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                if (picked == null) {
                    return;
                }
                chosen = matches.get(options[0].equals(picked) ? 0 : indexOf(options, picked));
            }
            book = chosen;
            bookTitle.setText(chosen.title);
            bookMeta.setText(chosen.authorName + "  ·  " + chosen.categoryName + "  ·  "
                    + chosen.availableCopies + " of " + chosen.totalCopies + " copies on the shelf");
            if (chosen.availableCopies <= 0) {
                bookNote.setText("Every copy of this title is out on loan.");
            }
        } catch (ServiceException ex) {
            bookNote.setText(ex.getMessage());
        }
    }

    private int indexOf(Object[] options, Object picked) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(picked)) {
                return i;
            }
        }
        return 0;
    }

    private void recordLoan() {
        if (student == null) {
            studentNote.setText("Find the student first.");
            return;
        }
        if (book == null) {
            bookNote.setText("Find the book first.");
            return;
        }
        actionNote.setText(" ");
        try {
            Borrowing loan = LibraryService.borrow(student.id, book.id, app.user);
            actionNote.setForeground(Theme.OK);
            actionNote.setText("Loan #" + loan.id + " recorded  ·  " + loan.bookTitle + "  ·  due "
                    + Dates.pretty(loan.dueDate) + "  ·  recorded by " + loan.processedBy);
            book = null;
            bookQuery.setText("");
            bookTitle.setText("No book selected");
            bookMeta.setText(" ");
            bookNote.setText(" ");
            refresh();
            findStudent();
        } catch (ServiceException ex) {
            actionNote.setForeground(Theme.DANGER);
            actionNote.setText(ex.getMessage());
        }
    }

    private void returnSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            status.setText("Select a loan in the list below first.");
            return;
        }
        int loanId = Integer.parseInt(model.getValueAt(table.convertRowIndexToModel(viewRow), 0).toString());
        actionNote.setText(" ");
        try {
            Borrowing loan = LibraryService.giveBack(loanId, app.user);
            actionNote.setForeground(Theme.OK);
            actionNote.setText(loan.bookTitle + " is back on the shelf  ·  returned "
                    + Dates.pretty(loan.returnDate));
            refresh();
            if (student != null) {
                findStudent();
            }
            refreshBookCard();
        } catch (ServiceException ex) {
            actionNote.setForeground(Theme.DANGER);
            actionNote.setText(ex.getMessage());
        }
    }

    /** Re-reads the card's own title so the shelf count cannot go stale after a return. */
    private void refreshBookCard() {
        if (book == null) {
            return;
        }
        try {
            Book fresh = null;
            for (Book candidate : LibraryService.books(book.isbn)) {
                if (book.isbn.equals(candidate.isbn)) {
                    fresh = candidate;
                    break;
                }
            }
            if (fresh == null) {
                return;
            }
            book = fresh;
            bookTitle.setText(fresh.title);
            bookMeta.setText(fresh.authorName + "  \u00b7  " + fresh.categoryName + "  \u00b7  "
                    + fresh.availableCopies + " of " + fresh.totalCopies + " copies on the shelf");
            bookNote.setText(fresh.availableCopies <= 0 ? "Every copy of this title is out on loan." : " ");
        } catch (ServiceException ex) {
            bookNote.setText(ex.getMessage());
        }
    }

    private void clearSelection() {
        student = null;
        book = null;
        studentCode.setText("");
        bookQuery.setText("");
        studentName.setText("No student selected");
        studentMeta.setText(" ");
        studentNote.setText(" ");
        bookTitle.setText("No book selected");
        bookMeta.setText(" ");
        bookNote.setText(" ");
    }

    // ------------------------------------------- entry points used by the demo capture tool

    public void demoFindStudent(String code) {
        studentCode.setText(code);
        findStudent();
    }

    public void demoFindBook(String query) {
        bookQuery.setText(query);
        findBook();
    }

    public void demoRecordLoan() {
        recordLoan();
    }

    public void demoReturnLoanOfStudent(String code) {
        for (int i = 0; i < table.getRowCount(); i++) {
            Object cell = model.getValueAt(table.convertRowIndexToModel(i), 2);
            if (cell != null && code.equals(cell.toString())) {
                table.setRowSelectionInterval(i, i);
                returnSelected();
                return;
            }
        }
        status.setText("No open loan for " + code + " in the list.");
    }

    public void demoReturnFirstOpenLoan() {
        if (table.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
            returnSelected();
        }
    }

    @Override
    public void refresh() {
        try {
            List<Borrowing> loans = LibraryService.openLoans();
            model.setRowCount(0);
            for (Borrowing b : loans) {
                model.addRow(new Object[]{b.id, b.studentName, b.facultyCode, b.bookTitle,
                        Dates.pretty(b.dueDate), b.status});
            }
            int[] stats = LibraryService.statistics();
            status.setText(loans.size() + " books are out  ·  " + stats[3] + " of them are overdue  ·  loan period "
                    + LibraryService.LOAN_PERIOD_DAYS + " days");
            app.refreshFooter();
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
