package lms.devtools;

import lms.db.Database;
import lms.db.SchemaBootstrap;
import lms.db.SeedData;
import lms.model.Book;
import lms.model.Borrowing;
import lms.model.CopyAudit;
import lms.model.Student;
import lms.model.User;
import lms.service.AuthService;
import lms.service.LibraryService;
import lms.service.ServiceException;

import java.io.File;
import java.util.List;

/**
 * Development helper, not part of the library workflow.
 *
 * Runs every business rule against a throw-away database and prints one line per
 * case, so the behaviour claimed in the report can be re-checked at any time with
 * a single command instead of by clicking.
 */
public final class RuleCheck {

    private static int passed = 0;
    private static int failed = 0;

    private interface Action { void run() throws ServiceException; }

    public static void main(String[] args) throws Exception {
        String db = System.getProperty("lms.db", "data/ruletest.db");
        File f = new File(db);
        if (f.exists() && !f.delete()) {
            throw new IllegalStateException("cannot delete " + db);
        }
        Database.init(db);
        SchemaBootstrap.ensureSchema();
        SeedData.seed();
        LibraryService.refreshOverdue();

        User admin = AuthService.authenticate("plan-a", "Admin@2026".toCharArray());
        User desk  = AuthService.authenticate("plan-a-desk", "Lib@2026".toCharArray());
        check("sign in as administrator (plan-a)", admin != null && "Administrator".equals(admin.role));
        check("sign in as librarian (plan-a-desk)", desk != null && "Librarian".equals(desk.role));
        check("wrong password refused", refused(() -> AuthService.authenticate("plan-a", "wrong".toCharArray())));
        check("unknown username refused", refused(() -> AuthService.authenticate("ghost", "Admin@2026".toCharArray())));

        final Student borrower2 = LibraryService.studentByFacultyCode("2420002");
        final Student borrower1 = LibraryService.studentByFacultyCode("2420001");
        final Student borrower3 = LibraryService.studentByFacultyCode("2420003");
        final Student borrower4 = LibraryService.studentByFacultyCode("2420004");
        final Student borrower5 = LibraryService.studentByFacultyCode("2420005");

        final Book effectiveJava = bookByIsbn("978-0134685991");
        final Book designPatterns = bookByIsbn("978-0201633610");
        final Book fundamentals = bookByIsbn("978-0133970777");

        check("suspended student cannot borrow",
              refused(() -> LibraryService.borrow(borrower4.id, effectiveJava.id, desk)));
        check("student with a late book cannot borrow",
              refused(() -> LibraryService.borrow(borrower1.id, effectiveJava.id, desk)));
        check("student at the three-book limit cannot borrow",
              refused(() -> LibraryService.borrow(borrower3.id, effectiveJava.id, desk)));
        final int before = bookByIsbn("978-0134685991").availableCopies;
        final Borrowing loan = LibraryService.borrow(borrower2.id, effectiveJava.id, desk);
        final int afterBorrow = bookByIsbn("978-0134685991").availableCopies;
        check("loan recorded for an active student with room", loan != null && loan.id > 0);
        check("copy left the shelf with the loan", afterBorrow == before - 1);

        check("second copy of the same title refused",
              refused(() -> LibraryService.borrow(borrower2.id, effectiveJava.id, desk)));

        LibraryService.giveBack(loan.id, desk);
        check("return puts the copy back", bookByIsbn("978-0134685991").availableCopies == before);

        // A student with no open loan is created only inside this throw-away database.
        Student probe = new Student();
        probe.facultyCode = "2429999";
        probe.fullName = "Rule Check Probe";
        probe.email = "probe@batu.edu.eg";
        probe.phone = "+201000000000";
        probe.status = "Active";
        LibraryService.saveStudent(probe, true);
        final Student spare = LibraryService.studentByFacultyCode("2429999");

        final Borrowing lastCopy = LibraryService.borrow(spare.id, designPatterns.id, desk);
        check("last copy of a title can be borrowed", lastCopy != null && lastCopy.id > 0);
        check("a title with no copy on the shelf cannot be borrowed",
              refused(() -> LibraryService.borrow(borrower2.id, designPatterns.id, desk)));
        LibraryService.giveBack(lastCopy.id, desk);

        check("a title with loan history cannot be deleted",
              refused(() -> LibraryService.deleteBook(effectiveJava.id)));

        Book shrink = bookByIsbn("978-1285741550");
        shrink.totalCopies = 0;
        check("copies owned cannot drop below the copies on loan",
              refused(() -> LibraryService.saveBook(shrink, false)));

        LibraryService.setStudentStatus(borrower4.id, "Active");
        check("student reactivated", "Active".equals(LibraryService.studentByFacultyCode("2420004").status));
        LibraryService.setStudentStatus(borrower4.id, "Suspended");
        check("student suspended again", "Suspended".equals(LibraryService.studentByFacultyCode("2420004").status));

        check("the last administrator cannot be disabled",
              refused(() -> AuthService.setActive(admin, admin.id, false)));

        Book duplicate = new Book();
        duplicate.isbn = "978-0134685991";
        duplicate.title = "Duplicate ISBN probe";
        duplicate.totalCopies = 1;
        duplicate.availableCopies = 1;
        duplicate.categoryId = effectiveJava.categoryId;
        duplicate.authorId = effectiveJava.authorId;
        check("duplicate ISBN refused", refused(() -> LibraryService.saveBook(duplicate, true)));

        Book added = new Book();
        added.isbn = "978-0000000001";
        added.title = "Rule Check Title";
        added.publicationYear = 2026;
        added.totalCopies = 2;
        added.availableCopies = 2;
        added.categoryId = effectiveJava.categoryId;
        added.authorId = effectiveJava.authorId;
        LibraryService.saveBook(added, true);
        Book stored = bookByIsbn("978-0000000001");
        check("a title with no loan history can be added and deleted",
              stored != null && deleteSucceeds(stored.id));

        check("search with no result returns an empty list",
              LibraryService.books("zzzz-no-such-title").isEmpty());
        check("overdue refresh marks late loans", LibraryService.overdueLoans().size() >= 1);

        int drift = 0;
        for (CopyAudit audit : LibraryService.copyAudit()) {
            if (audit.availableCopies != audit.expectedAvailable) {
                drift++;
            }
        }
        check("copy counts agree with the loan history", drift == 0);
        check("student with no open loan still exists (borrower 5)", borrower5 != null);

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static boolean deleteSucceeds(int bookId) {
        try {
            LibraryService.deleteBook(bookId);
            return bookByIsbn("978-0000000001") == null;
        } catch (ServiceException ex) {
            return false;
        }
    }

    private static Book bookByIsbn(String isbn) {
        try {
            for (Book b : LibraryService.books(isbn)) {
                if (isbn.equals(b.isbn)) {
                    return b;
                }
            }
        } catch (ServiceException ex) {
            throw new IllegalStateException(ex);
        }
        return null;
    }

    private static boolean refused(Action action) {
        try {
            action.run();
            return false;
        } catch (ServiceException ex) {
            return true;
        }
    }

    private static boolean failsAuth(String user, String password) {
        try {
            return AuthService.authenticate(user, password.toCharArray()) == null;
        } catch (ServiceException ex) {
            return true;
        }
    }

    private static void check(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + label);
        } else {
            failed++;
            System.out.println("FAIL  " + label);
        }
    }

    private RuleCheck() { }
}
