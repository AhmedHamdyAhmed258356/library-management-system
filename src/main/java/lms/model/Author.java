package lms.model;

public class Author {
    public int id;
    public String name;
    public String nationality;
    public int bookCount;

    public Author(int id, String name, String nationality) {
        this.id = id;
        this.name = name;
        this.nationality = nationality;
    }

    @Override
    public String toString() {
        return name;
    }
}
