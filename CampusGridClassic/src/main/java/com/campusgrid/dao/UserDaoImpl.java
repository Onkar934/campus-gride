package com.campusgrid.dao;

import com.campusgrid.model.User;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UserDaoImpl implements UserDao {
    private static final String SELECT = "SELECT id, username, password_hash, full_name, enabled, role_id, department_id, faculty_id, section_id FROM users";

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getLong("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setFullName(rs.getString("full_name"));
        u.setEnabled(rs.getBoolean("enabled"));
        u.setRoleId(rs.getLong("role_id"));
        u.setDepartmentId(Sql.longOrNull(rs, "department_id"));
        u.setFacultyId(Sql.longOrNull(rs, "faculty_id"));
        u.setSectionId(Sql.longOrNull(rs, "section_id"));
        return u;
    }

    @Override
    public User findByUsername(String username) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(SELECT + " WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public User findById(long id) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public List<User> findAll() {
        List<User> out = new ArrayList<User>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public long insert(User u) {
        String sql = "INSERT INTO users (username, password_hash, full_name, enabled, role_id, department_id, faculty_id, section_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setBoolean(4, u.isEnabled());
            ps.setLong(5, u.getRoleId());
            Sql.setLong(ps, 6, u.getDepartmentId());
            Sql.setLong(ps, 7, u.getFacultyId());
            Sql.setLong(ps, 8, u.getSectionId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void update(User u) {
        String sql = "UPDATE users SET username = ?, password_hash = ?, full_name = ?, enabled = ?, role_id = ?, department_id = ?, faculty_id = ?, section_id = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setBoolean(4, u.isEnabled());
            ps.setLong(5, u.getRoleId());
            Sql.setLong(ps, 6, u.getDepartmentId());
            Sql.setLong(ps, 7, u.getFacultyId());
            Sql.setLong(ps, 8, u.getSectionId());
            ps.setLong(9, u.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void updatePassword(long id, String passwordHash) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?")) {
            ps.setString(1, passwordHash);
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public int countEnabledWithRole(String roleName) {
        String sql = "SELECT COUNT(*) FROM users u JOIN roles r ON r.id = u.role_id WHERE r.name = ? AND u.enabled = TRUE";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }
}
