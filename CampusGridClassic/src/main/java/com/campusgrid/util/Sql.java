package com.campusgrid.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;

/** Small helpers for columns that may be NULL. */
public class Sql {
    public static Long longOrNull(ResultSet rs, String column) throws SQLException {
        long v = rs.getLong(column);
        return rs.wasNull() ? null : Long.valueOf(v);
    }

    public static Integer intOrNull(ResultSet rs, String column) throws SQLException {
        int v = rs.getInt(column);
        return rs.wasNull() ? null : Integer.valueOf(v);
    }

    public static void setLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) ps.setNull(index, Types.BIGINT);
        else ps.setLong(index, value.longValue());
    }

    public static void setString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, value);
    }

    /** Turns a JDBC failure into an unchecked one; a violated key becomes a conflict the browser can explain. */
    public static RuntimeException fail(SQLException e) {
        if (e instanceof SQLIntegrityConstraintViolationException) {
            return new ConflictException("This would duplicate an existing record, or the record is still used elsewhere (for example in a saved timetable)");
        }
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }
}
