package com.campusgrid.dao;

import com.campusgrid.model.MasterType;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Json;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MasterDaoImpl implements MasterDao {

    @Override
    public List<Map<String, Object>> list(MasterType type) {
        StringBuilder cols = new StringBuilder("id");
        for (MasterType.Field f : type.fields) cols.append(", ").append(f.column);
        String order = type.table.equals("periods") ? "ordinal_no" : "id";
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT " + cols + " FROM " + type.table + " ORDER BY " + order);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> row = Json.map("id", Long.valueOf(rs.getLong("id")));
                for (MasterType.Field f : type.fields) {
                    row.put(f.key, rs.getObject(f.column));
                }
                out.add(row);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public long insert(MasterType type, Map<String, Object> values) {
        StringBuilder cols = new StringBuilder();
        StringBuilder marks = new StringBuilder();
        for (String c : values.keySet()) {
            if (cols.length() > 0) {
                cols.append(", ");
                marks.append(", ");
            }
            cols.append(c);
            marks.append('?');
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT INTO " + type.table + " (" + cols + ") VALUES (" + marks + ")", Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, values, 1);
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
    public void update(MasterType type, long id, Map<String, Object> values) {
        StringBuilder set = new StringBuilder();
        for (String c : values.keySet()) {
            if (set.length() > 0) set.append(", ");
            set.append(c).append(" = ?");
        }
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE " + type.table + " SET " + set + " WHERE id = ?")) {
            int next = bind(ps, values, 1);
            ps.setLong(next, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    /** Sets every value in order and returns the index of the next parameter. */
    private int bind(PreparedStatement ps, Map<String, Object> values, int index) throws SQLException {
        for (Object v : values.values()) {
            ps.setObject(index++, v);
        }
        return index;
    }

    @Override
    public boolean exists(String table, long id) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + table + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void delete(String table, long id) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM " + table + " WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void deleteUnavailabilityOf(long facultyId) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("DELETE FROM faculty_unavailability WHERE faculty_id = ?")) {
            ps.setLong(1, facultyId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }
}
