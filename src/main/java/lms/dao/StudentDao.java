package lms.dao;

import lms.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class StudentDao {

    private static final String SELECT_BASE =
            "SELECT student_id, faculty_code, full_name, email, phone, status, registered_on FROM Students ";

    public static List<Student> search(Connection c, String keyword) throws SQLException {
        boolean filtered = keyword != null && !keyword.trim().isEmpty();
        String sql = SELECT_BASE
                   + (filtered ? "WHERE faculty_code LIKE ? OR full_name LIKE ? " : "")
                   + "ORDER BY faculty_code";
        List<Student> list = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            if (filtered) {
                String like = "%" + keyword.trim() + "%";
                ps.setString(1, like);
                ps.setString(2, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public static Student findById(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE student_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public static Student findByFacultyCode(Connection c, String code) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_BASE + "WHERE faculty_code = ?")) {
            ps.setString(1, code.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public static int insert(Connection c, Student s) throws SQLException {
        String sql = "INSERT INTO Students (faculty_code, full_name, email, phone, status, registered_on) "
                   + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.facultyCode);
            ps.setString(2, s.fullName);
            ps.setString(3, s.email);
            ps.setString(4, s.phone);
            ps.setString(5, s.status);
            ps.setString(6, s.registeredOn);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public static void update(Connection c, Student s) throws SQLException {
        String sql = "UPDATE Students SET faculty_code = ?, full_name = ?, email = ?, phone = ?, status = ? "
                   + "WHERE student_id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.facultyCode);
            ps.setString(2, s.fullName);
            ps.setString(3, s.email);
            ps.setString(4, s.phone);
            ps.setString(5, s.status);
            ps.setInt(6, s.id);
            ps.executeUpdate();
        }
    }

    public static void setStatus(Connection c, int id, String status) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE Students SET status = ? WHERE student_id = ?")) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    private static Student map(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.id = rs.getInt("student_id");
        s.facultyCode = rs.getString("faculty_code");
        s.fullName = rs.getString("full_name");
        s.email = rs.getString("email");
        s.phone = rs.getString("phone");
        s.status = rs.getString("status");
        s.registeredOn = rs.getString("registered_on");
        return s;
    }

public static void delete(Connection c, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM Students WHERE student_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
