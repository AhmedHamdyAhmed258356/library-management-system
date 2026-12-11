# Library Management System

Borg El Arab Technological University &middot; Java Programming &middot; Assignment 2

A desktop library system written in Java 8: Swing for the screens, JDBC for the data layer, and
SQLite for the database. It covers the work a small university library does at the desk: the
catalogue, authors and categories, the students who borrow, loans and returns, overdue tracking,
and two staff roles with different rights.

![Dashboard](screenshots/02-dashboard.png)

---

## Run it

| System | What to do |
| --- | --- |
| Windows | `build.bat`, then `run.bat` |
| macOS / Linux | `./build.sh`, then `./run.sh` |

You need **JDK 8 or newer** and nothing else. The SQLite JDBC driver ships in `lib/`, so there is no
database server to install and no dependency to download.

The first start creates `data/library.db` and fills it with sample data, so the catalogue is already
full the first time the window opens. `reset-data.bat` deletes that file if you want a clean start.

## Sign in

| Username | Password | Role |
| --- | --- | --- |
| `plan-a` | `Admin@2026` | Administrator |
| `plan-a-desk` | `Lib@2026` | Librarian |

Passwords are stored as salted PBKDF2 hashes, never as text. The administrator sees every screen,
including staff accounts. The librarian sees the desk screens only: the Staff accounts screen is not
in the menu, and the service layer refuses the call even if one is made.

## What it does

- Register books with their author and category, and edit or delete a title. A book that appears in
  a loan record, or an author who wrote a title, cannot be deleted: the refusal names the reason.
- Register students, suspend or reactivate one, and delete one who holds nothing.
- Borrow by student code and book title: the desk types the code, presses Find, types the title,
  presses Find, then Record loan.
- Refuse a loan when the student is not active, when every copy of the title is out, or when the
  student already holds three books. The refusal is written in the screen itself, in red, and says
  which rule stopped it. Nothing is written to the database.
- Return a book from the list of open loans: the loan is closed, the copy goes back on the shelf, and
  the shelf count changes in the same transaction.
- Overdue tracking: a loan with no return date and a due date in the past is late. The list is
  refreshed at sign-in and whenever a screen is opened, with the number of days late for each one.
- Staff accounts: create, edit and delete, with the last administrator protected from deletion.

| Catalogue | Borrow and return |
| --- | --- |
| ![Catalogue](screenshots/03-catalogue.png) | ![Borrow and return](screenshots/05-student-and-book-chosen.png) |

A refused loan, with the reason in the screen:

![A loan refused](screenshots/11-borrow-blocked.png)

## How it is built

```
src/main/java/lms/
  model/     plain data classes: Book, Author, Category, Student, Borrowing, User
  dao/       one class per table, prepared statements only, no business rules
  service/   LibraryService and AuthService: every rule lives here, inside transactions
  ui/        Swing screens, dialogs, and the small design system in Theme and UiKit
  db/        connection, schema bootstrap, sample data
  util/      dates and password hashing
sql/         schema.sql, the script the application runs at start-up
lib/         sqlite-jdbc and slf4j, so the project runs with no downloads
```

The screens never contain SQL, and the DAOs never decide what is legal. One rule is worth naming
because everything else depends on it:

```
available_copies = total_copies - (open loans for that title)
```

Borrowing and returning each write both sides of that equation inside one transaction, so the shelf
count can never drift from the loan history.

## Database

Six tables: `Categories`, `Authors`, `Books`, `Students`, `Users`, `Borrowings`. The design is in
third normal form, the foreign keys are declared with `ON DELETE RESTRICT`, and check constraints
hold the invariants that SQL can express, such as a due date that cannot fall before the borrow
date, and a returned loan that must carry a return date.

![Entity relationship diagram](docs/erd.png)

## Sample data

The seed is synthetic. Student codes, names, emails and phone numbers are placeholders
(`Student 01`, `student01@example.edu`), written so the project can be published without carrying
anyone's real record. The loans are dated relative to the day the database is created, so the
Overdue screen always has late loans to show, whichever day the project is opened.

## Development tools

The project ships with the small harness used to check it, in `lms.devtools`:

| Command | What it checks |
| --- | --- |
| `lms.devtools.RuleCheck` | 24 assertions over the business rules, on a throwaway database |
| `lms.devtools.FlowCheck` | walks the desk workflow through the screens and prints the row counts |
| `lms.devtools.ButtonAudit` | presses every button on every screen and reports silent failures |
| `lms.devtools.CaptureRunner` | re-creates the screenshots in this README from a running window |

Run one with `java -cp "build/classes:lib/*" lms.devtools.RuleCheck`.
