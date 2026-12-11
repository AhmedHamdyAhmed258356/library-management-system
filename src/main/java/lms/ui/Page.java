package lms.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** The frame every list screen shares: a heading, a toolbar, a table and a status line. */
public abstract class Page extends JPanel implements Refreshable {

    protected final MainFrame app;
    protected final DefaultTableModel model;
    protected final JTable table;
    protected final JPanel toolbar = new JPanel(new BorderLayout());
    private final JLabel status = new JLabel(" ");

    protected Page(MainFrame app, String title, String subtitle, String[] columns, int[] widths) {
        this.app = app;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.add(UiKit.header(title, subtitle));
        head.add(Box.createVerticalStrut(16));
        toolbar.setOpaque(false);
        head.add(toolbar);

        model = UiKit.model(columns);
        table = UiKit.table(model);
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JScrollPane scroll = UiKit.scroll(table);

        status.setFont(Theme.font(Font.PLAIN, 11));
        status.setForeground(Theme.MUTED);
        status.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 2));

        add(head, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
    }

    protected void setStatus(String text) {
        status.setForeground(Theme.MUTED);
        status.setText(text);
    }

    protected void setStatus(String text, java.awt.Color colour) {
        status.setForeground(colour);
        status.setText(text);
    }

    protected void addToolbar(Component left, Component right) {
        JPanel leftWrap = new JPanel();
        leftWrap.setLayout(new BoxLayout(leftWrap, BoxLayout.X_AXIS));
        leftWrap.setOpaque(false);
        if (left != null) {
            leftWrap.add(left);
        }
        JPanel rightWrap = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        rightWrap.setOpaque(false);
        if (right != null) {
            rightWrap.add(right);
        }
        toolbar.add(leftWrap, BorderLayout.WEST);
        toolbar.add(rightWrap, BorderLayout.EAST);
        toolbar.setPreferredSize(new Dimension(0, 38));
    }

    /** The value in the given column of the selected row, or null when nothing is selected. */
    protected Object selectedValue(int column) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getValueAt(table.convertRowIndexToModel(viewRow), column);
    }

    protected int selectedInt(int column) {
        Object value = selectedValue(column);
        return value == null ? -1 : Integer.parseInt(value.toString());
    }

    /**
     * True when a row is selected. When nothing is selected the person is told in a
     * dialog as well as on the status line, so a click never looks like it did nothing.
     */
    protected boolean requireRow(String action) {
        if (table.getSelectedRow() >= 0) {
            return true;
        }
        setStatus("Select a row in the table first.", Theme.DANGER);
        UiKit.warn(this, "Nothing selected",
                "Select a row in the table first, then choose " + action + ".");
        return false;
    }

    protected void clearSelectionMessage() {
        setStatus(" ");
    }
}
