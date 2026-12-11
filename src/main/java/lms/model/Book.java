package lms.model;

public class Book {
    public int id;
    public String isbn;
    public String title;
    public Integer publicationYear;
    public int totalCopies;
    public int availableCopies;
    public int categoryId;
    public int authorId;
    public String categoryName;
    public String authorName;

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    @Override
    public String toString() {
        return title;
    }
}
