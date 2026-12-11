package lms.ui;

import lms.model.Book;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import java.util.List;

/** The catalogue screen: search, add, edit and delete titles. */
public class BooksPanel extends Page {

    private final JTextField search = UiKit.field(24);

    public BooksPanel(MainFrame app) {
        super(app, "Book catalogue",
                "Every title the library owns, with the number of copies on the shelf right now.",
                new String[]{"#", "ISBN", "Title", "Author", "Category", "Year", "Copies", "On shelf"},
                new int[]{40, 130, 330, 175, 165, 60, 65, 75});

        search.setToolTipText("Search by title, ISBN, author or category");
        JButton find = UiKit.primary("Search");
        find.addActionListener(e -> refresh());
        search.addActionListener(e -> refresh());
        JButton clear = UiKit.secondary("Clear");
        clear.addActionListener(e -> {
            search.setText("");
            refresh();
        });

        JButton add = UiKit.primary("Add book");
        add.addActionListener(e -> openEditor(null));
        JButton edit = UiKit.secondary("Edit");
        edit.addActionListener(e -> {
            if (!requireRow("Edit")) {
                return;
            }
            openEditor(findBook(selectedInt(0)));
        });
        JButton remove = UiKit.danger("Delete");
        remove.addActionListener(e -> deleteSelected());

        addToolbar(UiKit.row(8, search, find, clear), UiKit.row(8, add, edit, remove));
    }

    private Book findBook(int id) {
        try {
            for (Book book : LibraryService.books("")) {
                if (book.id == id) {
                    return book;
                }
            }
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
        return null;
    }

    private void openEditor(Book existing) {
        try {
            BookDialog dialog = new BookDialog(app, existing, LibraryService.authors(), LibraryService.categories(),
                    book -> {
                        try {
                            LibraryService.saveBook(book, existing == null);
                            return null;
                        } catch (ServiceException ex) {
                            return ex.getMessage();
                        }
                    });
            dialog.setVisible(true);
            refresh();
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }

    private void deleteSelected() {
        if (!requireRow("Delete")) {
            return;
        }
        int id = selectedInt(0);
        String title = String.valueOf(selectedValue(2));
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete \"" + title + "\" from the catalogue?", "Delete book", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            LibraryService.deleteBook(id);
            refresh();
            setStatus("Deleted \"" + title + "\".");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }

    @Override
    public void refresh() {
        try {
            List<Book> books = LibraryService.books(search.getText());
            model.setRowCount(0);
            for (Book b : books) {
                model.addRow(new Object[]{
                        b.id, b.isbn, b.title, b.authorName, b.categoryName,
                        b.publicationYear == null ? "-" : b.publicationYear,
                        b.totalCopies, b.availableCopies
                });
            }
            int[] stats = LibraryService.statistics();
            setStatus(books.size() + " titles shown  ·  " + stats[1] + " copies on the shelf  ·  "
                    + stats[2] + " books on loan  ·  " + stats[3] + " overdue");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
