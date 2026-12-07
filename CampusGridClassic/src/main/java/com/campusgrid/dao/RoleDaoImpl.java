package com.campusgrid.dao;

import com.campusgrid.model.Role;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class RoleDaoImpl implements RoleDao {

    @Override
    public int count() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM roles");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public List<Role> findAll() {
        return query("SELECT id, name, label, color FROM roles ORDER BY id", null);
    }

    @Override
    public Role findById(long id) {
        List<Role> list = query("SELECT id, name, label, color FROM roles WHERE id = ?", Long.valueOf(id));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Role findByName(String name) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id FROM roles WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? findById(rs.getLong(1)) : null;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    private List<Role> query(String sql, Long id) {
        List<Role> out = new ArrayList<Role>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (id != null) ps.setLong(1, id.longValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Role r = new Role();
                    r.setId(rs.getLong("id"));
                    r.setName(rs.getString("name"));
                    r.setLabel(rs.getString("label"));
                    r.setColor(rs.getString("color"));
                    out.add(r);
                }
            }
            try (PreparedStatement p2 = con.prepareStatement("SELECT permission FROM role_permissions WHERE role_id = ? ORDER BY permission")) {
                for (Role r : out) {
                    p2.setLong(1, r.getId());
                    try (ResultSet rs = p2.executeQuery()) {
                        while (rs.next()) r.getPermissions().add(rs.getString(1));
                    }
                }
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public long insert(Role role) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO roles (name, label, color) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, role.getName());
            ps.setString(2, role.getLabel());
            ps.setString(3, role.getColor());
            ps.executeUpdate();
            long id;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getLong(1);
            }
            role.setId(id);
            setPermissions(id, role.getPermissions());
            return id;
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void setPermissions(long roleId, List<String> permissions) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement del = con.prepareStatement("DELETE FROM role_permissions WHERE role_id = ?");
                 PreparedStatement ins = con.prepareStatement("INSERT INTO role_permissions (role_id, permission) VALUES (?, ?)")) {
                del.setLong(1, roleId);
                del.executeUpdate();
                for (String p : permissions) {
                    ins.setLong(1, roleId);
                    ins.setString(2, p);
                    ins.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }
}
