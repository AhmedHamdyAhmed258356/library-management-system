package lms.model;

public class User {
    public int id;
    public String username;
    public String fullName;
    public String role;
    public boolean active;
    public String createdOn;

    public boolean isAdministrator() {
        return "Administrator".equals(role);
    }

    @Override
    public String toString() {
        return fullName + " (" + role + ")";
    }
}
