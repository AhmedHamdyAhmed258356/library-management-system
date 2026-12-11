package lms.service;

import lms.dao.AuthorDao;
import lms.dao.BookDao;
import lms.dao.BorrowingDao;
import lms.dao.CategoryDao;
import lms.dao.StudentDao;
import lms.dao.UserDao;
import lms.db.Database;
import lms.model.Author;
import lms.model.Book;
import lms.model.Borrowing;
import lms.model.Category;
import lms.model.CopyAudit;
import lms.model.Student;
import lms.model.User;
import lms.util.Dates;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * The business layer.
 *
 * Every rule that the report describes lives here, in one place, and every
 * rule that changes more than one table runs inside a single transaction:
 * either the loan row and the copy count are both saved, or neither is.
 */
public class LibraryService {

    /** Library policy: a loan lasts 14 days. */
    public static final int LOAN_PERIOD_DAYS = 14;
    /** Library policy: a student may hold at most 3 books at a time. */
    public static final int MAX_OPEN_LOANS = 3;

    // ---------------------------------------------------------------- catalogue

    public static List<Book> books(String keyword) throws ServiceException {
        try (Connection c = Database.connect()) {
            return BookDao.search(c, keyword);
        } catch (SQLException ex) {
            throw new ServiceException("The catalogue could not be read: " + ex.getMessage(), ex);
        }
    }

    public static void saveBook(Book book, boolean isNew) throws ServiceException {
        validateBook(book);
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                if (isNew) {
                    book.availableCopies = book.totalCopies;
                    book.id = BookDao.insert(c, book);
                } else {
                    Book current = BookDao.findById(c, book.id);
                    if (current == null) {
                        throw new ServiceException("This book is no longer in the catalogue.");
                    }
                    int open = BorrowingDao.openLoanCountForBook(c, book.id);
                    if (book.totalCopies < open) {
                        throw new ServiceException("The library owns " + open + " copies of this title right now, "
                                + "so the total cannot be set below " + open + ".");
                    }
                    BookDao.update(c, book);
                    BookDao.setTotalCopies(c, book.id, book.totalCopies);
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        } catch (ServiceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The book could not be saved."), ex);
        }
    }

    public static void deleteBook(int bookId) throws ServiceException {
        try (Connection c = Database.connect()) {
            if (BorrowingDao.openLoanCountForBook(c, bookId) > 0) {
                throw new ServiceException("This title is still on loan. Take it back before deleting it.");
            }
            int history = BookDao.loanHistoryCount(c, bookId);
            if (history > 0) {
                throw new ServiceException("This title appears in " + history + " loan record"
                        + (history == 1 ? "" : "s") + ", so the catalogue keeps it. Deleting it would leave "
                        + "those loans pointing at a book that no longer exists.");
            }
            BookDao.delete(c, bookId);
        } catch (ServiceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The book could not be deleted."), ex);
        }
    }

    public static List<Category> categories() throws ServiceException {
        try (Connection c = Database.connect()) {
            return CategoryDao.findAll(c);
        } catch (SQLException ex) {
            throw new ServiceException("The categories could not be read: " + ex.getMessage(), ex);
        }
    }

    public static void addCategory(String name) throws ServiceException {
        if (isBlank(name)) {
            throw new ServiceException("Enter the category name.");
        }
        try (Connection c = Database.connect()) {
            CategoryDao.insert(c, name.trim());
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The category could not be saved."), ex);
        }
    }

    public static void renameCategory(int id, String name) throws ServiceException {
        if (isBlank(name)) {
            throw new ServiceException("Enter the category name.");
        }
        try (Connection c = Database.connect()) {
            CategoryDao.rename(c, id, name.trim());
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The category could not be renamed."), ex);
        }
    }

    public static void deleteCategory(int id) throws ServiceException {
        try (Connection c = Database.connect()) {
            int books = BookDao.countByCategory(c, id);
            if (books > 0) {
                throw new ServiceException("This category holds " + books + " title" + (books == 1 ? "" : "s")
                        + ", so it cannot be removed. Move or delete " + (books == 1 ? "that title" : "those titles")
                        + " first.");
            }
            CategoryDao.delete(c, id);
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The category could not be deleted."), ex);
        }
    }

    public static List<Author> authors() throws ServiceException {
        try (Connection c = Database.connect()) {
            return AuthorDao.findAll(c);
        } catch (SQLException ex) {
            throw new ServiceException("The authors could not be read: " + ex.getMessage(), ex);
        }
    }

    public static void saveAuthor(Author author, boolean isNew) throws ServiceException {
        if (isBlank(author.name)) {
            throw new ServiceException("Enter the author's name.");
        }
        try (Connection c = Database.connect()) {
            if (isNew) {
                AuthorDao.insert(c, author.name.trim(), trimToNull(author.nationality));
            } else {
                AuthorDao.update(c, author.id, author.name.trim(), trimToNull(author.nationality));
            }
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The author could not be saved."), ex);
        }
    }

    public static void deleteAuthor(int id) throws ServiceException {
        try (Connection c = Database.connect()) {
            int books = BookDao.countByAuthor(c, id);
            if (books > 0) {
                throw new ServiceException("This author wrote " + books + " title" + (books == 1 ? "" : "s")
                        + " in the catalogue, so the author cannot be removed. Move or delete "
                        + (books == 1 ? "that title" : "those titles") + " first.");
            }
            AuthorDao.delete(c, id);
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The author could not be deleted."), ex);
        }
    }

    // ----------------------------------------------------------------- students

    public static List<Student> students(String keyword) throws ServiceException {
        try (Connection c = Database.connect()) {
            return StudentDao.search(c, keyword);
        } catch (SQLException ex) {
            throw new ServiceException("The student list could not be read: " + ex.getMessage(), ex);
        }
    }

    public static Student studentByFacultyCode(String code) throws ServiceException {
        try (Connection c = Database.connect()) {
            return StudentDao.findByFacultyCode(c, code);
        } catch (SQLException ex) {
            throw new ServiceException("The student could not be read: " + ex.getMessage(), ex);
        }
    }

    public static void saveStudent(Student student, boolean isNew) throws ServiceException {
        if (isBlank(student.facultyCode)) {
            throw new ServiceException("The faculty code is required.");
        }
        if (isBlank(student.fullName)) {
            throw new ServiceException("The student's full name is required.");
        }
        if (isBlank(student.registeredOn)) {
            student.registeredOn = Dates.today();
        }
        try (Connection c = Database.connect()) {
            if (isNew) {
                StudentDao.insert(c, student);
            } else {
                StudentDao.update(c, student);
            }
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The student could not be saved."), ex);
        }
    }

    public static void setStudentStatus(int studentId, String status) throws ServiceException {
        try (Connection c = Database.connect()) {
            StudentDao.setStatus(c, studentId, status);
        } catch (SQLException ex) {
            throw new ServiceException("The student status could not be changed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Removes a borrower who has never taken a book. A student with loan history is
     * kept, because the loans are the library's record of what happened.
     */
    public static void deleteStudent(int studentId) throws ServiceException {
        try (Connection c = Database.connect()) {
            Student student = StudentDao.findById(c, studentId);
            if (student == null) {
                throw new ServiceException("This student is no longer registered.");
            }
            int open = BorrowingDao.openLoanCount(c, studentId);
            if (open > 0) {
                throw new ServiceException(student.fullName + " still holds " + open
                        + (open == 1 ? " book" : " books") + ". Take " + (open == 1 ? "it" : "them")
                        + " back before removing the student.");
            }
            int history = BorrowingDao.loanHistoryCountForStudent(c, studentId);
            if (history > 0) {
                throw new ServiceException(student.fullName + " has " + history + " loan record"
                        + (history == 1 ? "" : "s") + ", so the student stays on the register. Suspend the "
                        + "account instead if they should not borrow.");
            }
            StudentDao.delete(c, studentId);
        } catch (ServiceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The student could not be removed."), ex);
        }
    }

    // -------------------------------------------------------------- circulation

    /**
     * Records a loan. The checks run in the order the report lists them, and
     * the new row plus the copy count are committed together.
     */
    public static Borrowing borrow(int studentId, int bookId, User staff) throws ServiceException {
        if (staff == null) {
            throw new ServiceException("Sign in before recording a loan.");
        }
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                Student student = StudentDao.findById(c, studentId);
                if (student == null) {
                    throw new ServiceException("Choose a registered student first.");
                }
                Book book = BookDao.findById(c, bookId);
                if (book == null) {
                    throw new ServiceException("Choose a book from the catalogue first.");
                }
                if (!student.isActive()) {
                    throw new ServiceException(student.fullName + " is suspended, so no loan can be recorded.");
                }
                if (book.availableCopies <= 0) {
                    throw new ServiceException("Every copy of \"" + book.title + "\" is out on loan.");
                }
                int openLoans = BorrowingDao.openLoanCount(c, studentId);
                if (openLoans >= MAX_OPEN_LOANS) {
                    throw new ServiceException(student.fullName + " already holds " + openLoans
                            + " books, which is the limit of " + MAX_OPEN_LOANS + ".");
                }
                if (BorrowingDao.hasOverdue(c, studentId)) {
                    throw new ServiceException(student.fullName + " has an overdue book. "
                            + "It must come back before another loan is recorded.");
                }
                if (BorrowingDao.hasOpenLoanForBook(c, studentId, bookId)) {
                    throw new ServiceException(student.fullName + " already holds a copy of \"" + book.title + "\".");
                }

                String today = Dates.today();
                String due = Dates.plusDays(today, LOAN_PERIOD_DAYS);
                int id = BorrowingDao.insert(c, bookId, studentId, staff.id, today, due);
                BookDao.adjustAvailable(c, bookId, -1);
                c.commit();
                return BorrowingDao.findById(c, id);
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        } catch (ServiceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The loan could not be recorded."), ex);
        }
    }

    /** Closes a loan and puts the copy back on the shelf, in one transaction. */
    public static Borrowing giveBack(int borrowingId, User staff) throws ServiceException {
        if (staff == null) {
            throw new ServiceException("Sign in before recording a return.");
        }
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                Borrowing loan = BorrowingDao.findById(c, borrowingId);
                if (loan == null) {
                    throw new ServiceException("That loan no longer exists.");
                }
                if (loan.returnDate != null) {
                    throw new ServiceException("This book was already returned on " + Dates.pretty(loan.returnDate) + ".");
                }
                BorrowingDao.markReturned(c, borrowingId, Dates.today());
                BookDao.adjustAvailable(c, loan.bookId, +1);
                c.commit();
                return BorrowingDao.findById(c, borrowingId);
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        } catch (ServiceException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new ServiceException(translate(ex, "The return could not be recorded."), ex);
        }
    }

    /** Applies the overdue rule to every open loan and reports how many changed. */
    public static int refreshOverdue() throws ServiceException {
        try (Connection c = Database.connect()) {
            return BorrowingDao.refreshOverdue(c);
        } catch (SQLException ex) {
            throw new ServiceException("The overdue status could not be refreshed: " + ex.getMessage(), ex);
        }
    }

    public static List<Borrowing> openLoans() throws ServiceException {
        try (Connection c = Database.connect()) {
            return BorrowingDao.findOpen(c);
        } catch (SQLException ex) {
            throw new ServiceException("The loan list could not be read: " + ex.getMessage(), ex);
        }
    }

    public static List<Borrowing> overdueLoans() throws ServiceException {
        try (Connection c = Database.connect()) {
            return BorrowingDao.findOverdue(c);
        } catch (SQLException ex) {
            throw new ServiceException("The overdue list could not be read: " + ex.getMessage(), ex);
        }
    }

    public static List<Borrowing> recentLoans(int limit) throws ServiceException {
        try (Connection c = Database.connect()) {
            return BorrowingDao.findRecent(c, limit);
        } catch (SQLException ex) {
            throw new ServiceException("The loan history could not be read: " + ex.getMessage(), ex);
        }
    }

    public static List<Borrowing> loansOfStudent(int studentId) throws ServiceException {
        try (Connection c = Database.connect()) {
            return BorrowingDao.findByStudent(c, studentId);
        } catch (SQLException ex) {
            throw new ServiceException("The student's loans could not be read: " + ex.getMessage(), ex);
        }
    }

    public static List<CopyAudit> copyAudit() throws ServiceException {
        try (Connection c = Database.connect()) {
            return BookDao.audit(c);
        } catch (SQLException ex) {
            throw new ServiceException("The copy audit could not be read: " + ex.getMessage(), ex);
        }
    }

    public static List<User> staff() throws ServiceException {
        try (Connection c = Database.connect()) {
            return UserDao.findAll(c);
        } catch (SQLException ex) {
            throw new ServiceException("The staff list could not be read: " + ex.getMessage(), ex);
        }
    }

    /** Counters shown on the catalogue header: titles, copies on the shelf, open loans, overdue. */
    public static int[] statistics() throws ServiceException {
        try (Connection c = Database.connect()) {
            int[] stats = new int[4];
            stats[0] = scalar(c, "SELECT COUNT(*) FROM Books");
            stats[1] = scalar(c, "SELECT COALESCE(SUM(available_copies),0) FROM Books");
            stats[2] = scalar(c, "SELECT COUNT(*) FROM Borrowings WHERE return_date IS NULL");
            stats[3] = scalar(c, "SELECT COUNT(*) FROM Borrowings WHERE return_date IS NULL AND due_date < date('now')");
            return stats;
        } catch (SQLException ex) {
            throw new ServiceException("The statistics could not be read: " + ex.getMessage(), ex);
        }
    }

    private static int scalar(Connection c, String sql) throws SQLException {
        try (java.sql.PreparedStatement ps = c.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ----------------------------------------------------------------- helpers

    private static void validateBook(Book book) throws ServiceException {
        if (isBlank(book.isbn)) {
            throw new ServiceException("The ISBN is required.");
        }
        if (isBlank(book.title)) {
            throw new ServiceException("The title is required.");
        }
        if (book.categoryId <= 0) {
            throw new ServiceException("Choose a category.");
        }
        if (book.authorId <= 0) {
            throw new ServiceException("Choose an author.");
        }
        if (book.totalCopies < 0) {
            throw new ServiceException("The number of copies cannot be negative.");
        }
        if (book.publicationYear != null && (book.publicationYear < 1450 || book.publicationYear > 2100)) {
            throw new ServiceException("The publication year looks wrong.");
        }
    }

    private static String translate(SQLException ex, String fallback) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (message.contains("UNIQUE constraint failed: Books.isbn")) {
            return "Another book already uses this ISBN.";
        }
        if (message.contains("UNIQUE constraint failed: Students.faculty_code")) {
            return "Another student already has this faculty code.";
        }
        if (message.contains("UNIQUE constraint failed: Users.username")) {
            return "This username is already used.";
        }
        if (message.contains("UNIQUE constraint failed: Categories.category_name")) {
            return "This category already exists.";
        }
        if (message.contains("FOREIGN KEY constraint failed")) {
            return "This record is used by other records, so it cannot be removed.";
        }
        return fallback + " " + message;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
