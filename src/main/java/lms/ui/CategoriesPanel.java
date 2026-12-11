package lms.ui;

import lms.model.Category;
import lms.service.LibraryService;
import lms.service.ServiceException;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import java.util.List;

/** Subject groups. A category that still has books cannot be deleted, which keeps the catalogue honest. */
public class CategoriesPanel extends Page {

    public CategoriesPanel(MainFrame app) {
        super(app, "Categories",
                "Subject groups used to classify the catalogue and to filter it at the desk.",
                new String[]{"#", "Category", "Books"}, new int[]{60, 420, 100});

        JButton add = UiKit.primary("Add category");
        add.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Category name:", "Add category",
                    JOptionPane.PLAIN_MESSAGE);
            if (name == null) {
                return;
            }
            try {
                LibraryService.addCategory(name);
                refresh();
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        JButton rename = UiKit.secondary("Rename");
        rename.addActionListener(e -> {
            if (!requireRow("Rename")) {
                return;
            }
            int id = selectedInt(0);
            String name = JOptionPane.showInputDialog(this, "New name:", selectedValue(1));
            if (name == null) {
                return;
            }
            try {
                LibraryService.renameCategory(id, name);
                refresh();
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        JButton remove = UiKit.danger("Delete");
        remove.addActionListener(e -> {
            if (!requireRow("Delete")) {
                return;
            }
            int id = selectedInt(0);
            String name = String.valueOf(selectedValue(1));
            int answer = JOptionPane.showConfirmDialog(this, "Delete the category " + name + "?",
                    "Delete category", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                LibraryService.deleteCategory(id);
                refresh();
                setStatus("Deleted the category " + name + ".", Theme.OK);
            } catch (ServiceException ex) {
                UiKit.error(this, ex.getMessage());
            }
        });
        addToolbar(null, UiKit.row(8, add, rename, remove));
    }

    @Override
    public void refresh() {
        try {
            List<Category> categories = LibraryService.categories();
            model.setRowCount(0);
            for (Category c : categories) {
                model.addRow(new Object[]{c.id, c.name, c.bookCount});
            }
            setStatus(categories.size() + " categories");
        } catch (ServiceException ex) {
            UiKit.error(this, ex.getMessage());
        }
    }
}
