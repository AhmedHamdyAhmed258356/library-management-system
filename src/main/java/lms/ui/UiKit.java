package lms.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.LayoutManager;

/** Small builders so every screen looks the same without repeating the same twenty lines. */
public final class UiKit {

    private UiKit() { }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 21));
        label.setForeground(Theme.INK);
        return label;
    }

    public static JLabel subtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 12));
        label.setForeground(Theme.MUTED);
        return label;
    }

    public static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 13));
        label.setForeground(Theme.INK);
        return label;
    }

    public static JLabel caption(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(Theme.font(Font.BOLD, 10));
        label.setForeground(Theme.MUTED);
        return label;
    }

    public static JButton primary(String text) {
        return button(text, Theme.ACCENT, Color.WHITE, Theme.ACCENT_DRK);
    }

    public static JButton secondary(String text) {
        return button(text, Color.WHITE, Theme.INK, new Color(0xE8EDF3));
    }

    public static JButton danger(String text) {
        return button(text, Color.WHITE, Theme.DANGER, new Color(0xF7E9E8));
    }

    private static JButton button(String text, Color background, Color foreground, Color hover) {
        final JButton button = new JButton(text) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        button.setFont(Theme.font(Font.BOLD, 12));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(background.equals(Color.WHITE) ? Theme.LINE : background, 1, true),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.putClientProperty("hover", hover);
        button.getModel().addChangeListener(e -> {
            boolean over = button.getModel().isRollover() || button.getModel().isPressed();
            button.setBackground(over ? hover : background);
            button.repaint();
        });
        return button;
    }

    public static JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(Theme.font(Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        field.setBackground(Color.WHITE);
        field.setForeground(Theme.INK);
        return field;
    }

    /** Makes a combo box match the flat fields around it instead of the platform gradient. */
    public static void flatten(javax.swing.JComboBox<?> combo) {
        combo.setBackground(Color.WHITE);
        combo.setForeground(Theme.INK);
        combo.setFont(Theme.font(Font.PLAIN, 13));
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 2)));
        combo.setUI(new javax.swing.plaf.basic.BasicComboBoxUI());
    }

    public static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1, true),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        return panel;
    }

    public static JPanel row(int gap, Component... items) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        panel.setOpaque(false);
        for (Component item : items) {
            panel.add(item);
        }
        return panel;
    }

    public static DefaultTableModel model(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(32);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Color.WHITE);
        table.setForeground(Theme.INK);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setSelectionBackground(new Color(0xE3EDF7));
        table.setSelectionForeground(Theme.INK);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setDefaultRenderer(Object.class, new RowRenderer());
        // Column widths follow the content, so a long name or title is never cut
        // off with an ellipsis in front of a reader.
        model.addTableModelListener(e -> fitColumns(table));
        // The frame is laid out after the first rows arrive, so the columns are
        // measured again once the table knows how wide it really is.
        table.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                fitColumns(table);
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 34));
        header.setDefaultRenderer(new HeaderRenderer());
        return table;
    }

    /**
     * Gives every column at least the width its widest value needs, so nothing is
     * truncated with an ellipsis. The table still spreads leftover space across the
     * columns, because JTable never shrinks a column below its minimum width.
     */
    public static void fitColumns(JTable table) {
        if (table.getColumnCount() == 0) {
            return;
        }
        FontMetrics fm = table.getFontMetrics(table.getFont());
        int padding = 26;
        int cap = 470;
        int total = 0;
        for (int c = 0; c < table.getColumnCount(); c++) {
            Object header = table.getColumnModel().getColumn(c).getHeaderValue();
            int width = fm.stringWidth(header == null ? "" : header.toString()) + padding;
            for (int r = 0; r < table.getRowCount(); r++) {
                Object value = table.getValueAt(r, c);
                if (value != null) {
                    width = Math.max(width, fm.stringWidth(value.toString()) + padding);
                }
            }
            width = Math.min(width, cap);
            TableColumn column = table.getColumnModel().getColumn(c);
            column.setMinWidth(width);
            column.setPreferredWidth(width);
            column.setWidth(width);
            total += width;
        }
        // Leftover space goes to the widest column, so the table still fills its
        // frame instead of leaving a white strip on the right.
        Component parent = table.getParent();
        if (parent != null && parent.getWidth() > total) {
            int widest = 0;
            int best = -1;
            for (int c = 0; c < table.getColumnCount(); c++) {
                int width = table.getColumnModel().getColumn(c).getWidth();
                if (width > best) {
                    best = width;
                    widest = c;
                }
            }
            TableColumn column = table.getColumnModel().getColumn(widest);
            column.setPreferredWidth(best + parent.getWidth() - total);
            column.setWidth(best + parent.getWidth() - total);
        }
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createLineBorder(Theme.LINE, 1, true));
        pane.getViewport().setBackground(Color.WHITE);
        pane.setBackground(Color.WHITE);
        return pane;
    }

    public static JLabel pill(String text, Color background, Color foreground) {
        JLabel label = new JLabel(text, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setFont(Theme.font(Font.BOLD, 10));
        label.setOpaque(false);
        label.setBackground(background);
        label.setForeground(foreground);
        label.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return label;
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Not allowed", JOptionPane.ERROR_MESSAGE);
    }

    /** A refusal the person must see: nothing happened, and this is why. */
    public static void warn(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static JPanel header(String title, String subtitle) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        panel.add(UiKit.title(title), BorderLayout.NORTH);
        panel.add(UiKit.subtitle(subtitle), BorderLayout.CENTER);
        return panel;
    }

    public static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static JPanel topBar(Component left, Component right) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftWrap.setOpaque(false);
        leftWrap.add(left);
        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightWrap.setOpaque(false);
        rightWrap.add(right);
        panel.add(leftWrap, BorderLayout.WEST);
        panel.add(rightWrap, BorderLayout.EAST);
        return panel;
    }

    public static void style(Component... components) {
        for (Component component : components) {
            if (component instanceof JComponent) {
                ((JComponent) component).setOpaque(false);
            }
        }
    }

    public static Insets insets(int value) {
        return new Insets(value, value, value, value);
    }

    // ------------------------------------------------------------ renderers

    private static final class RowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (!selected) {
                c.setBackground(row % 2 == 0 ? Color.WHITE : Theme.STRIPE);
                c.setForeground(Theme.INK);
            }
            String text = value == null ? "" : value.toString();
            if ("Overdue".equals(text)) {
                c.setForeground(Theme.DANGER);
                c.setFont(Theme.font(Font.BOLD, 13));
            } else if ("Returned".equals(text)) {
                c.setForeground(Theme.MUTED);
                c.setFont(Theme.font(Font.PLAIN, 13));
            } else if ("Borrowed".equals(text)) {
                c.setForeground(Theme.ACCENT_DRK);
                c.setFont(Theme.font(Font.PLAIN, 13));
            } else if ("Suspended".equals(text) || "Disabled".equals(text)) {
                c.setForeground(Theme.DANGER);
            } else if ("Active".equals(text)) {
                c.setForeground(Theme.OK);
            } else {
                c.setFont(Theme.font(Font.PLAIN, 13));
            }
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            return c;
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            label.setBackground(Theme.HEADER_BG);
            label.setForeground(Theme.MUTED);
            label.setFont(Theme.font(Font.BOLD, 11));
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            label.setOpaque(true);
            return label;
        }
    }
}
