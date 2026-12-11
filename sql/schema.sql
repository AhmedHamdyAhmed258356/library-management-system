-- ============================================================================
--  Library Management System (LMS) - physical schema
--  Borg El Arab Technological University | Java Programming | Assignment 2
--  Target DBMS : SQLite 3.45 (JDBC driver org.xerial:sqlite-jdbc)
--  Every statement is written to be re-runnable, so the schema can be
--  applied to an existing database without destroying data.
-- ============================================================================

-- 1. Reference tables -------------------------------------------------------

CREATE TABLE IF NOT EXISTS Categories (
    category_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    category_name TEXT    NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS Authors (
    author_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    author_name TEXT NOT NULL,
    nationality TEXT
);

-- 2. Catalogue --------------------------------------------------------------

CREATE TABLE IF NOT EXISTS Books (
    book_id          INTEGER PRIMARY KEY AUTOINCREMENT,
    isbn             TEXT    NOT NULL UNIQUE,
    title            TEXT    NOT NULL,
    publication_year INTEGER CHECK (publication_year BETWEEN 1450 AND 2100),
    total_copies     INTEGER NOT NULL DEFAULT 1 CHECK (total_copies >= 0),
    available_copies INTEGER NOT NULL DEFAULT 1
                     CHECK (available_copies >= 0 AND available_copies <= total_copies),
    category_id      INTEGER NOT NULL
                     REFERENCES Categories(category_id) ON DELETE RESTRICT ON UPDATE CASCADE,
    author_id        INTEGER NOT NULL
                     REFERENCES Authors(author_id)       ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 3. Borrowers and staff ----------------------------------------------------

CREATE TABLE IF NOT EXISTS Students (
    student_id    INTEGER PRIMARY KEY AUTOINCREMENT,
    faculty_code  TEXT NOT NULL UNIQUE,
    full_name     TEXT NOT NULL,
    email         TEXT,
    phone         TEXT,
    status        TEXT NOT NULL DEFAULT 'Active'
                  CHECK (status IN ('Active','Suspended')),
    registered_on TEXT NOT NULL DEFAULT (date('now'))
                  CHECK (date(registered_on) IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS Users (
    user_id       INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    full_name     TEXT NOT NULL,
    role          TEXT NOT NULL CHECK (role IN ('Administrator','Librarian')),
    is_active     INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
    created_on    TEXT NOT NULL DEFAULT (date('now'))
);

-- 4. Circulation ------------------------------------------------------------

CREATE TABLE IF NOT EXISTS Borrowings (
    borrowing_id INTEGER PRIMARY KEY AUTOINCREMENT,
    book_id      INTEGER NOT NULL REFERENCES Books(book_id)       ON DELETE RESTRICT,
    student_id   INTEGER NOT NULL REFERENCES Students(student_id) ON DELETE RESTRICT,
    processed_by INTEGER NOT NULL REFERENCES Users(user_id)       ON DELETE RESTRICT,
    borrow_date  TEXT NOT NULL CHECK (date(borrow_date) IS NOT NULL),
    due_date     TEXT NOT NULL CHECK (date(due_date)   IS NOT NULL),
    return_date  TEXT          CHECK (return_date IS NULL OR date(return_date) IS NOT NULL),
    status       TEXT NOT NULL CHECK (status IN ('Borrowed','Overdue','Returned')),
    CONSTRAINT chk_due_after_borrow   CHECK (due_date >= borrow_date),
    CONSTRAINT chk_return_after_borrow CHECK (return_date IS NULL OR return_date >= borrow_date),
    CONSTRAINT chk_status_matches_date
        CHECK ( (status = 'Returned' AND return_date IS NOT NULL)
             OR (status IN ('Borrowed','Overdue') AND return_date IS NULL) )
);

-- 5. Indexes ----------------------------------------------------------------

CREATE INDEX IF NOT EXISTS idx_books_title    ON Books(title);
CREATE INDEX IF NOT EXISTS idx_books_author   ON Books(author_id);
CREATE INDEX IF NOT EXISTS idx_books_category ON Books(category_id);
CREATE INDEX IF NOT EXISTS idx_borrow_book    ON Borrowings(book_id, status);
CREATE INDEX IF NOT EXISTS idx_borrow_student ON Borrowings(student_id, status);
CREATE INDEX IF NOT EXISTS idx_borrow_due     ON Borrowings(due_date) WHERE return_date IS NULL;

-- 6. Views ------------------------------------------------------------------

-- Every loan that is still out, with the number of days it is late (0 or less
-- when it is not late). The application reads the Overdue screen from here.
CREATE VIEW IF NOT EXISTS v_open_loans AS
SELECT b.borrowing_id, b.book_id, b.student_id, b.processed_by,
       b.borrow_date, b.due_date, b.status,
       CAST(julianday(date('now')) - julianday(b.due_date) AS INTEGER) AS days_overdue
FROM   Borrowings b
WHERE  b.return_date IS NULL;

-- Consistency audit: shows the copy count the design says a book must have,
-- next to the count that is actually stored.
CREATE VIEW IF NOT EXISTS v_copy_audit AS
SELECT bk.book_id,
       bk.title,
       bk.total_copies,
       bk.available_copies,
       (SELECT COUNT(*) FROM Borrowings b
         WHERE b.book_id = bk.book_id AND b.return_date IS NULL) AS open_loans,
       bk.total_copies -
       (SELECT COUNT(*) FROM Borrowings b
         WHERE b.book_id = bk.book_id AND b.return_date IS NULL) AS expected_available
FROM   Books bk;
