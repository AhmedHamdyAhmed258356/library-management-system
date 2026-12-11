package lms.db;

import lms.dao.BorrowingDao;
import lms.util.Dates;
import lms.util.Passwords;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Sample data for a first run.
 *
 * The catalogue and the students are fixed, but the loans are written
 * relative to today, so the Overdue screen always has real late loans to show
 * whenever the project is opened.
 */
public final class SeedData {

    private SeedData() { }

    public static boolean isSeeded() throws SQLException {
        try (Connection c = Database.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Users")) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public static void seed() throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                seedStaff(c);
                seedCategories(c);
                seedAuthors(c);
                seedBooks(c);
                seedStudents(c);
                seedBorrowings(c);
                recomputeAvailability(c);
                BorrowingDao.refreshOverdue(c);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    private static void seedStaff(Connection c) throws SQLException {
        // The two accounts belong to the team that built the system, so no invented
        // name appears on the dashboard, on a loan or in the staff list.
        staff(c, "plan-a",      "Admin@2026", "Plan A",       "Administrator");
        staff(c, "plan-a-desk", "Lib@2026",   "Plan A Desk",  "Librarian");
    }

    private static void staff(Connection c, String username, String password,
                              String fullName, String role) throws SQLException {
        String sql = "INSERT INTO Users (username, password_hash, full_name, role, is_active, created_on) "
                   + "VALUES (?,?,?,?,1,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, Passwords.hash(password));
            ps.setString(3, fullName);
            ps.setString(4, role);
            ps.setString(5, "2026-09-15");
            ps.executeUpdate();
        }
    }

    private static void seedCategories(Connection c) throws SQLException {
        String[] names = {
            "Computer Science", "Database Systems", "Economics", "English Language",
            "History", "Islamic Studies", "Literature", "Mathematics",
            "Physics", "Software Engineering"
        };
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO Categories (category_name) VALUES (?)")) {
            for (String name : names) {
                ps.setString(1, name);
                ps.executeUpdate();
            }
        }
    }

    private static void seedAuthors(Connection c) throws SQLException {
        String[][] authors = {
            {"Herbert Schildt", "American"},
            {"Cay S. Horstmann", "American"},
            {"Robert Sedgewick", "American"},
            {"Abraham Silberschatz", "American"},
            {"Ramez Elmasri", "American"},
            {"Thomas Connolly", "British"},
            {"Ian Sommerville", "British"},
            {"Andrew S. Tanenbaum", "Dutch"},
            {"Naguib Mahfouz", "Egyptian"},
            {"Taha Hussein", "Egyptian"},
            {"Yusuf Idris", "Egyptian"},
            {"Ahmed Shawqi", "Egyptian"},
            {"Stephen Hawking", "British"},
            {"James Stewart", "Canadian"},
            {"Kenneth H. Rosen", "American"},
            {"Daniel Liang", "American"},
            {"Joshua Bloch", "American"},
            {"Robert C. Martin", "American"},
            {"Kathy Sierra", "American"},
            {"N. Gregory Mankiw", "American"},
            {"Raymond Murphy", "British"},
            {"William L. Cleveland", "American"},
            {"Safi-ur-Rahman al-Mubarakpuri", "Indian"},
            {"Erich Gamma", "Swiss"}
        };
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO Authors (author_name, nationality) VALUES (?,?)")) {
            for (String[] author : authors) {
                ps.setString(1, author[0]);
                ps.setString(2, author[1]);
                ps.executeUpdate();
            }
        }
    }

    private static void seedBooks(Connection c) throws SQLException {
        String[][] books = {
            {"978-1260463415", "Java: The Complete Reference, 12th Edition", "2022", "5", "Computer Science", "Herbert Schildt"},
            {"978-0135166307", "Core Java, Volume I: Fundamentals", "2018", "4", "Computer Science", "Cay S. Horstmann"},
            {"978-0134685991", "Effective Java, 3rd Edition", "2018", "3", "Computer Science", "Joshua Bloch"},
            {"978-1491910771", "Head First Java, 3rd Edition", "2022", "4", "Computer Science", "Kathy Sierra"},
            {"978-0133761313", "Introduction to Java Programming, Comprehensive", "2014", "5", "Computer Science", "Daniel Liang"},
            {"978-0321573513", "Algorithms, 4th Edition", "2011", "3", "Computer Science", "Robert Sedgewick"},
            {"978-1118063330", "Operating System Concepts, 9th Edition", "2012", "4", "Computer Science", "Abraham Silberschatz"},
            {"978-0133591620", "Modern Operating Systems, 4th Edition", "2014", "3", "Computer Science", "Andrew S. Tanenbaum"},
            {"978-0133970777", "Fundamentals of Database Systems, 7th Edition", "2015", "5", "Database Systems", "Ramez Elmasri"},
            {"978-1292061184", "Database Systems: A Practical Approach, 6th Edition", "2014", "3", "Database Systems", "Thomas Connolly"},
            {"978-0133943030", "Software Engineering, 10th Edition", "2015", "4", "Software Engineering", "Ian Sommerville"},
            {"978-0132350884", "Clean Code", "2008", "3", "Software Engineering", "Robert C. Martin"},
            {"978-0201633610", "Design Patterns: Elements of Reusable Object-Oriented Software", "1994", "2", "Software Engineering", "Erich Gamma"},
            {"978-1285741550", "Calculus: Early Transcendentals, 8th Edition", "2015", "6", "Mathematics", "James Stewart"},
            {"978-1259676512", "Discrete Mathematics and Its Applications, 8th Edition", "2018", "4", "Mathematics", "Kenneth H. Rosen"},
            {"978-0553380163", "A Brief History of Time", "1988", "2", "Physics", "Stephen Hawking"},
            {"978-0385264664", "Palace Walk", "1956", "3", "Literature", "Naguib Mahfouz"},
            {"978-9774247859", "The Days (Al-Ayyam)", "1929", "2", "Literature", "Taha Hussein"},
            {"978-9774165603", "The Call of the Curlew", "1968", "2", "Literature", "Yusuf Idris"},
            {"978-9953290316", "Al-Shawqiyyat: The Collected Poems", "1927", "2", "Literature", "Ahmed Shawqi"},
            {"978-1305585126", "Principles of Economics, 8th Edition", "2017", "4", "Economics", "N. Gregory Mankiw"},
            {"978-0813348339", "A History of the Modern Middle East, 5th Edition", "2012", "2", "History", "William L. Cleveland"},
            {"978-1108457651", "English Grammar in Use, 5th Edition", "2019", "5", "English Language", "Raymond Murphy"},
            {"978-9960899551", "The Sealed Nectar", "2002", "3", "Islamic Studies", "Safi-ur-Rahman al-Mubarakpuri"}
        };
        String sql = "INSERT INTO Books (isbn, title, publication_year, total_copies, available_copies, "
                   + "                   category_id, author_id) "
                   + "VALUES (?,?,?,?,?, "
                   + "        (SELECT category_id FROM Categories WHERE category_name = ?), "
                   + "        (SELECT author_id   FROM Authors    WHERE author_name   = ?))";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] book : books) {
                int total = Integer.parseInt(book[3]);
                ps.setString(1, book[0]);
                ps.setString(2, book[1]);
                ps.setInt(3, Integer.parseInt(book[2]));
                ps.setInt(4, total);
                ps.setInt(5, total);
                ps.setString(6, book[4]);
                ps.setString(7, book[5]);
                ps.executeUpdate();
            }
        }
    }

    private static void seedStudents(Connection c) throws SQLException {
        // Sample borrowers. The codes, names, emails and phone numbers below are
        // placeholders written for this project: no real student record is stored in,
        // or published with, this repository. Swap them for real rows from the
        // registrar's file when the library goes live.
        String[][] students = {
            {"2420001", "Student 01", "student01@example.edu", "+201000000001", "Active"},
            {"2420002", "Student 02", "student02@example.edu", "+201000000002", "Active"},
            {"2420003", "Student 03", "student03@example.edu", "+201000000003", "Active"},
            {"2420004", "Student 04", "student04@example.edu", "+201000000004", "Suspended"},
            {"2420005", "Student 05", "student05@example.edu", "+201000000005", "Active"},
            {"2420006", "Student 06", "student06@example.edu", "+201000000006", "Active"},
            {"2420007", "Student 07", "student07@example.edu", "+201000000007", "Active"},
            {"2420008", "Student 08", "student08@example.edu", "+201000000008", "Active"},
            {"2420009", "Student 09", "student09@example.edu", "+201000000009", "Active"},
            {"2420010", "Student 10", "student10@example.edu", "+201000000010", "Active"},
            {"2420011", "Student 11", "student11@example.edu", "+201000000011", "Active"},
            {"2420012", "Student 12", "student12@example.edu", "+201000000012", "Active"},
            {"2420013", "Student 13", "student13@example.edu", "+201000000013", "Active"},
            {"2420014", "Student 14", "student14@example.edu", "+201000000014", "Active"}
        };
        String sql = "INSERT INTO Students (faculty_code, full_name, email, phone, status, registered_on) "
                   + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] s : students) {
                ps.setString(1, s[0]);
                ps.setString(2, s[1]);
                ps.setString(3, s[2]);
                ps.setString(4, s[3]);
                ps.setString(5, s[4]);
                ps.setString(6, "2026-09-20");
                ps.executeUpdate();
            }
        }
    }

    private static void seedBorrowings(Connection c) throws SQLException {
        // {isbn, faculty code, days since borrow, days since return (-1 = still out), staff username}
        // Seven loans are still out and four of those are past their due date, so the
        // Overdue screen and both refusal paths can be demonstrated with a team member's name.
        String[][] loans = {
            // Student 01: one loan three days late, so the overdue refusal has a face
            {"978-1260463415", "2420001", "18", "-1",  "plan-a-desk"},
            {"978-0135166307", "2420001", "40", "33",  "plan-a-desk"},
            {"978-0321573513", "2420001", "95", "88",  "plan-a"},
            // Student 02: one book out and nothing late, so the successful loan in the demo has a clean borrower
            {"978-0133970777", "2420002", "20", "12",  "plan-a-desk"},
            {"978-1491910771", "2420002", "3",  "-1",  "plan-a-desk"},
            {"978-0134685991", "2420002", "55", "47",  "plan-a"},
            {"978-1108457651", "2420002", "65", "58",  "plan-a-desk"},
            // Student 03: three out, which is the limit, and one of them late
            {"978-1285741550", "2420003", "20", "-1",  "plan-a-desk"},
            {"978-0201633610", "2420003", "4",  "-1",  "plan-a"},
            {"978-1292061184", "2420003", "1",  "-1",  "plan-a-desk"},
            {"978-1118063330", "2420003", "70", "62",  "plan-a-desk"},
            {"978-9774247859", "2420003", "25", "18",  "plan-a"},
            // Student 04: suspended, with history but nothing on loan
            {"978-0133943030", "2420004", "30", "22",  "plan-a-desk"},
            {"978-1259676512", "2420004", "45", "38",  "plan-a"},
            // Student 05: one loan thirty-five days old, long overdue
            {"978-1108457651", "2420005", "35", "-1",  "plan-a-desk"},
            {"978-0385264664", "2420005", "50", "42",  "plan-a"},
            {"978-9960899551", "2420005", "15", "9",   "plan-a"},
            {"978-0553380163", "2420005", "80", "70",  "plan-a-desk"},
            {"978-1305585126", "2420005", "100","95",  "plan-a"},
            // The rest of the student body: recent loans spread across people and books,
            // none of them late, so the dashboard reads like a working library.
            {"978-0132350884", "2420006", "2",  "-1",  "plan-a-desk"},
            {"978-0135166307", "2420006", "30", "24",  "plan-a"},
            {"978-0321573513", "2420007", "5",  "-1",  "plan-a-desk"},
            {"978-1259676512", "2420007", "40", "33",  "plan-a-desk"},
            {"978-1118063330", "2420008", "6",  "-1",  "plan-a"},
            {"978-0385264664", "2420009", "60", "52",  "plan-a-desk"},
            {"978-1108457651", "2420009", "90", "80",  "plan-a"},
            {"978-1305585126", "2420010", "8",  "-1",  "plan-a-desk"},
            {"978-0553380163", "2420011", "20", "14",  "plan-a"},
            {"978-9960899551", "2420012", "4",  "-1",  "plan-a-desk"}
        };
        String sql = "INSERT INTO Borrowings (book_id, student_id, processed_by, borrow_date, due_date, "
                   + "                        return_date, status) "
                   + "VALUES ((SELECT book_id    FROM Books    WHERE isbn = ?), "
                   + "        (SELECT student_id FROM Students WHERE faculty_code = ?), "
                   + "        (SELECT user_id    FROM Users    WHERE username = ?), "
                   + "        ?, ?, ?, ?)";
        String today = Dates.today();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] loan : loans) {
                int borrowDaysAgo = Integer.parseInt(loan[2]);
                int returnDaysAgo = Integer.parseInt(loan[3]);
                String borrowDate = Dates.plusDays(today, -borrowDaysAgo);
                String dueDate = Dates.plusDays(borrowDate, 14);
                ps.setString(1, loan[0]);
                ps.setString(2, loan[1]);
                ps.setString(3, loan[4]);
                ps.setString(4, borrowDate);
                ps.setString(5, dueDate);
                if (returnDaysAgo < 0) {
                    ps.setNull(6, java.sql.Types.VARCHAR);
                    ps.setString(7, "Borrowed");
                } else {
                    ps.setString(6, Dates.plusDays(today, -returnDaysAgo));
                    ps.setString(7, "Returned");
                }
                ps.executeUpdate();
            }
        }
    }

    /** Sets every copy count from the loan history, so the sample data obeys the copy rule. */
    private static void recomputeAvailability(Connection c) throws SQLException {
        String sql = "UPDATE Books SET available_copies = total_copies - "
                   + "(SELECT COUNT(*) FROM Borrowings b WHERE b.book_id = Books.book_id AND b.return_date IS NULL)";
        try (Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }
}
