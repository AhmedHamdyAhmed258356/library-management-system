package lms.model;

/** One row of the circulation history, already joined with the names it needs to be shown. */
public class Borrowing {
    public int id;
    public int bookId;
    public String bookTitle;
    public String isbn;
    public int studentId;
    public String studentName;
    public String facultyCode;
    public String processedBy;
    public String borrowDate;
    public String dueDate;
    public String returnDate;
    public String status;
    public int daysOverdue;
}
