package lms.ui;

import lms.model.Author;
import lms.model.Book;
import lms.model.Category;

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
import java.util.List;

/** Add or edit one catalogue record. The dialog stays open when a rule rejects the data. */
public class BookDialog extends JDialog {

    public interface Saver {
        /** Returns null when the book was saved, or the message to show. */
        String save(Book book);
    }

    private final JTextField isbn = UiKit.field(20);
    private final JTextField title = UiKit.field(20);
    private final JTextField year = UiKit.field(20);
    private final JTextField copies = UiKit.field(20);
    private final JComboBox<Author> author;
    private final JComboBox<Category> category;
    private final JLabel message = new JLabel(" ");
    private final Book book;
    private final Saver saver;

    public BookDialog(JFrame owner, Book existing, List<Author> authors, List<Category> categories, Saver saver) {
        super(owner, existing == null ? "Add a book" : "Edit book", true);
        this.book = existing == null ? new Book() : existing;
        this.saver = saver;
        this.author = new JComboBox<>(authors.toArray(new Author[0]));
        this.category = new JComboBox<>(categories.toArray(new Category[0]));
        UiKit.flatten(this.author);
        UiKit.flatten(this.category);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(24, 26, 18, 26));

        JLabel heading = new JLabel(existing == null ? "New catalogue record" : "Edit catalogue record");
        heading.setFont(Theme.font(Font.BOLD, 17));
        heading.setForeground(Theme.INK);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(heading);
        form.add(Box.createVerticalStrut(4));
        JLabel sub = new JLabel("The number of copies is the number the library owns, not the number on loan.");
        sub.setFont(Theme.font(Font.PLAIN, 11));
        sub.setForeground(Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(sub);
        form.add(Box.createVerticalStrut(18));

        addField(form, "ISBN", isbn);
        addField(form, "Title", title);
        addField(form, "Author", author);
        addField(form, "Category", category);
        addField(form, "Publication year", year);
        addField(form, existing == null ? "Copies owned" : "Copies owned (in total)", copies);

        message.setFont(Theme.font(Font.PLAIN, 11));
        message.setForeground(Theme.DANGER);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(message);

        if (existing != null) {
            isbn.setText(existing.isbn);
            title.setText(existing.title);
            year.setText(existing.publicationYear == null ? "" : existing.publicationYear.toString());
            copies.setText(Integer.toString(existing.totalCopies));
            selectAuthor(existing.authorId);
            selectCategory(existing.categoryId);
        } else {
            copies.setText("1");
        }

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setBackground(Color.WHITE);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 26, 22, 26));
        JButton cancel = UiKit.secondary("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton save = UiKit.primary("Save book");
        save.addActionListener(e -> onSave());
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(save);

        setLayout(new BorderLayout());
        getContentPane().setBackground(Color.WHITE);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(470, 596);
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
        if (field instanceof javax.swing.JComponent) {
            ((javax.swing.JComponent) field).setAlignmentX(Component.LEFT_ALIGNMENT);
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            if (field instanceof JTextField) {
                ((JTextField) field).setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.LINE, 1, true),
                        BorderFactory.createEmptyBorder(6, 9, 6, 9)));
            }
        }
        form.add(field);
        form.add(Box.createVerticalStrut(12));
    }

    private void selectAuthor(int id) {
        for (int i = 0; i < author.getItemCount(); i++) {
            if (author.getItemAt(i).id == id) {
                author.setSelectedIndex(i);
                return;
            }
        }
    }

    private void selectCategory(int id) {
        for (int i = 0; i < category.getItemCount(); i++) {
            if (category.getItemAt(i).id == id) {
                category.setSelectedIndex(i);
                return;
            }
        }
    }

    private void onSave() {
        book.isbn = isbn.getText().trim();
        book.title = title.getText().trim();
        book.publicationYear = year.getText().trim().isEmpty() ? null : parseInt(year.getText());
        book.totalCopies = parseInt(copies.getText());
        book.authorId = author.getItemAt(author.getSelectedIndex()).id;
        book.categoryId = category.getItemAt(category.getSelectedIndex()).id;
        book.authorName = author.getItemAt(author.getSelectedIndex()).name;
        book.categoryName = category.getItemAt(category.getSelectedIndex()).name;
        String error = saver.save(book);
        if (error == null) {
            dispose();
        } else {
            message.setText(error);
        }
    }

    private Integer parseInt(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
