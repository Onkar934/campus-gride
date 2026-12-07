package com.campusgrid.dao;

import com.campusgrid.model.AuditLog;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AuditDaoImpl implements AuditDao {

    @Override
    public void insert(String username, String action, String detail) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO audit_log (at, username, action, detail) VALUES (?, ?, ?, ?)")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setString(2, cut(username, 40));
            ps.setString(3, cut(action, 40));
            ps.setString(4, cut(detail, 300));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public List<AuditLog> latest(int count) {
        List<AuditLog> out = new ArrayList<AuditLog>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT at, username, action, detail FROM audit_log ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, count);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditLog l = new AuditLog();
                    l.setAt(rs.getTimestamp("at").toLocalDateTime());
                    l.setUsername(rs.getString("username"));
                    l.setAction(rs.getString("action"));
                    l.setDetail(rs.getString("detail"));
                    out.add(l);
                }
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    private static String cut(String s, int n) {
        return s == null ? "" : s.length() <= n ? s : s.substring(0, n);
    }
}
