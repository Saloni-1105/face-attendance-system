package com.attendance;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All database work related to students. */
public class StudentDAO {

    /** Adds a student and returns the new student id (-1 if failed). */
    public int addStudent(String name, String rollNo, String parentEmail) {
        String sql = "INSERT INTO students (name, roll_no, parent_email) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, rollNo);
            ps.setString(3, parentEmail.isEmpty() ? null : parentEmail);
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.out.println("Could not add student: " + e.getMessage());
        }
        return -1;
    }

    /** Returns true if a student with this roll number already exists. */
    public boolean rollExists(String rollNo) {
        String sql = "SELECT COUNT(*) FROM students WHERE roll_no = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, rollNo);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        return false;
    }

    /** Every student: each row = {id, roll no, name, parent email}. */
    public List<String[]> getAllStudents() {
        List<String[]> rows = new ArrayList<>();
        String sql = "SELECT id, roll_no, name, parent_email FROM students ORDER BY roll_no";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String email = rs.getString("parent_email");
                rows.add(new String[]{
                        String.valueOf(rs.getInt("id")),
                        rs.getString("roll_no"),
                        rs.getString("name"),
                        email == null ? "" : email
                });
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        return rows;
    }

    /** Deletes a student and all of their attendance records. Returns true if deleted. */
    public boolean deleteStudent(int studentId) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);   // both deletes succeed together, or none of them
            try (PreparedStatement deleteAttendance =
                         con.prepareStatement("DELETE FROM attendance WHERE student_id = ?");
                 PreparedStatement deleteStudent =
                         con.prepareStatement("DELETE FROM students WHERE id = ?")) {
                deleteAttendance.setInt(1, studentId);
                deleteAttendance.executeUpdate();

                deleteStudent.setInt(1, studentId);
                int deleted = deleteStudent.executeUpdate();

                con.commit();
                return deleted > 0;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("Could not delete student: " + e.getMessage());
            return false;
        }
    }

    /** Returns a map of studentId -> name (used to show names on the camera). */
    public Map<Integer, String> getAllNames() {
        Map<Integer, String> map = new HashMap<>();
        String sql = "SELECT id, name FROM students";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) map.put(rs.getInt("id"), rs.getString("name"));
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
        return map;
    }
}