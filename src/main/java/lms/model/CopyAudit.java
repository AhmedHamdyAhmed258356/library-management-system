package lms.model;

/** A row of the v_copy_audit view: stored copy count against the count the rules require. */
public class CopyAudit {
    public int bookId;
    public String title;
    public int totalCopies;
    public int availableCopies;
    public int openLoans;
    public int expectedAvailable;

    public boolean isConsistent() {
        return availableCopies == expectedAvailable;
    }
}
