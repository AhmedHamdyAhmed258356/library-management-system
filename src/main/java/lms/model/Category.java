package lms.model;

public class Category {
    public int id;
    public String name;
    public int bookCount;

    public Category(int id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
