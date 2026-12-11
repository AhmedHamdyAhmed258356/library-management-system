package lms.ui;

import lms.model.Author;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridLayout;
import java.util.List;

/** Authors are stored once and shared by every book they wrote. */
public class AuthorsPanel extends Page {

    public AuthorsPanel(MainFrame app) {
        super(app, "Authors",
                "One row per author. A book points at its author instead of repeating the name.",
                new String[]{"#", "Author", "Nationality", "Books"}, new int[]{50, 340, 200, 100});

        JButton add = UiKit.primary("Add author");
        add.addActionListener(e -> edit(null));
        JButton change = UiKit.secondary("Edit");
        change.addActionListener(e -> {
            if (!requireRow("Edit")) {
                return;
            }
            edit(current(selectedInt(0)));
        });
        JButton remove = UiKit.danger("Delete");
        remove.addActionListener(e -> {
            if (!requireRow("Delete")) {
                return;
            }
            int id = selectedInt(0);
            String name = String.valueOf(selectedValue(1));
            int answer = JOptionPane.showConfirmDialog(this, "Delete the author " + name + "?",
                    "Delete author", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                LibraryService.deleteAuthor(id);
                refresh();
                setStatus("Deleted the author " + name + ".", Theme.OK);
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        addToolbar(null, UiKit.row(8, add, change, remove));
    }

    private Author current(int id) {
        try {
            for (Author author : LibraryService.authors()) {
                if (author.id == id) {
                    return author;
                }
            }
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
        return null;
    }

    private void edit(Author existing) {
        JTextField name = UiKit.field(18);
        JTextField nationality = UiKit.field(18);
        if (existing != null) {
            name.setText(existing.name);
            nationality.setText(existing.nationality == null ? "" : existing.nationality);
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        form.add(new JLabel("Author name"));
        form.add(name);
        form.add(new JLabel("Nationality (optional)"));
        form.add(nationality);
        int answer = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add author" : "Edit author", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Author author = existing == null ? new Author(0, name.getText(), nationality.getText()) : existing;
            author.name = name.getText();
            author.nationality = nationality.getText();
            LibraryService.saveAuthor(author, existing == null);
            refresh();
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }

    @Override
    public void refresh() {
        try {
            List<Author> authors = LibraryService.authors();
            model.setRowCount(0);
            for (Author a : authors) {
                model.addRow(new Object[]{a.id, a.name,
                        a.nationality == null ? "-" : a.nationality, a.bookCount});
            }
            setStatus(authors.size() + " authors on file");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
