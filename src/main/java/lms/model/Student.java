package lms.model;

public class Student {
    public int id;
    public String facultyCode;
    public String fullName;
    public String email;
    public String phone;
    public String status;
    public String registeredOn;

    public boolean isActive() {
        return "Active".equals(status);
    }

    @Override
    public String toString() {
        return facultyCode + " - " + fullName;
    }
}
