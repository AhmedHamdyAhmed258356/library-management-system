package lms.ui;

import lms.model.Borrowing;
import lms.model.Student;
import lms.service.LibraryService;
import lms.service.ServiceException;
import lms.util.Dates;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/** The landing screen: the four numbers that describe the library today, then what needs attention. */
public class DashboardPanel extends JPanel implements Refreshable {

    private final JLabel titles = new JLabel("0");
    private final JLabel titlesSub = new JLabel(" ");
    private final JLabel students = new JLabel("0");
    private final JLabel studentsSub = new JLabel(" ");
    private final JLabel loans = new JLabel("0");
    private final JLabel loansSub = new JLabel(" ");
    private final JLabel overdue = new JLabel("0");
    private final JLabel overdueSub = new JLabel(" ");

    private final DefaultTableModel overdueModel =
            UiKit.model(new String[]{"Student", "Faculty code", "Book", "Due", "Days late"});
    private final DefaultTableModel recentModel =
            UiKit.model(new String[]{"Student", "Faculty code", "Book", "Borrowed", "Due", "Status"});

    public DashboardPanel(MainFrame app) {
        setLayout(new BorderLayout(0, 16));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        JPanel heading = UiKit.header("Library overview",
                "The state of the library right now, read from the database every time this screen opens.");
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(heading);
        head.add(Box.createVerticalStrut(18));
        head.add(stats());

        JPanel lists = new JPanel(new GridLayout(2, 1, 0, 16));
        lists.setOpaque(false);
        lists.add(listCard("Needs attention", "Books that are past their due date, oldest first",
                overdueModel, new int[]{210, 120, 430, 110, 90}));
        lists.add(listCard("Latest activity", "The most recent loans recorded at the desk",
                recentModel, new int[]{200, 120, 380, 110, 110, 100}));

        add(head, BorderLayout.NORTH);
        add(lists, BorderLayout.CENTER);
    }

    private JPanel stats() {
        JPanel row = new JPanel(new GridLayout(1, 4, 16, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(0, 128));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.add(statCard("Titles in the catalogue", titles, titlesSub, Theme.ACCENT));
        row.add(statCard("Registered students", students, studentsSub, Theme.OK));
        row.add(statCard("Books on loan", loans, loansSub, new Color(0x9A6B21)));
        row.add(statCard("Overdue", overdue, overdueSub, Theme.DANGER));
        return row;
    }

    private JPanel statCard(String caption, JLabel value, JLabel sub, Color accent) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true),
                BorderFactory.createEmptyBorder(14, 18, 12, 18)));

        JLabel label = UiKit.caption(caption);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        value.setFont(Theme.font(Font.BOLD, 28));
        value.setForeground(Theme.INK);
        value.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel bar = new JPanel();
        bar.setBackground(accent);
        bar.setMaximumSize(new Dimension(36, 3));
        bar.setPreferredSize(new Dimension(36, 3));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(label);
        card.add(Box.createVerticalStrut(8));
        card.add(value);
        card.add(Box.createVerticalStrut(4));
        card.add(bar);
        card.add(Box.createVerticalStrut(8));
        card.add(sub);
        return card;
    }

    private JPanel listCard(String title, String subtitle, DefaultTableModel model, int[] widths) {
        JPanel card = UiKit.card(new BorderLayout(0, 8));
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 14));
        t.setForeground(Theme.INK);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel s = UiKit.subtitle(subtitle);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(t);
        head.add(s);

        JTable table = UiKit.table(model);
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.setRowHeight(26);
        card.add(head, BorderLayout.NORTH);
        card.add(UiKit.scroll(table), BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        try {
            int[] s = LibraryService.statistics();
            List<Student> registered = LibraryService.students("");
            int suspended = 0;
            for (Student student : registered) {
                if (!student.isActive()) {
                    suspended++;
                }
            }
            titles.setText(Integer.toString(s[0]));
            titlesSub.setText(s[1] + " copies on the shelf");
            students.setText(Integer.toString(registered.size()));
            studentsSub.setText(suspended + " suspended");
            loans.setText(Integer.toString(s[2]));
            loansSub.setText("of " + (s[1] + s[2]) + " copies owned");
            overdue.setText(Integer.toString(s[3]));
            overdueSub.setText(s[3] == 0 ? "nothing to chase today" : "follow up at the desk");

            overdueModel.setRowCount(0);
            for (Borrowing b : LibraryService.overdueLoans()) {
                if (overdueModel.getRowCount() >= 4) {
                    break;
                }
                overdueModel.addRow(new Object[]{b.studentName, b.facultyCode, b.bookTitle,
                        Dates.pretty(b.dueDate), b.daysOverdue});
            }

            recentModel.setRowCount(0);
            for (Borrowing b : LibraryService.recentLoans(4)) {
                recentModel.addRow(new Object[]{b.studentName, b.facultyCode, b.bookTitle,
                        Dates.pretty(b.borrowDate), Dates.pretty(b.dueDate), b.status});
            }
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
