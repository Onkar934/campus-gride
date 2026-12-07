package com.campusgrid.dao;

import com.campusgrid.model.Entry;
import com.campusgrid.model.Timetable;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class TimetableDaoImpl implements TimetableDao {
    private static final String SELECT = "SELECT id, name, status, created_at, created_by, placed, total, quality, took_ms FROM timetables";

    private Timetable map(ResultSet rs) throws SQLException {
        Timetable t = new Timetable();
        t.setId(rs.getLong("id"));
        t.setName(rs.getString("name"));
        t.setStatus(rs.getString("status"));
        t.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        t.setCreatedBy(rs.getString("created_by"));
        t.setPlaced(rs.getInt("placed"));
        t.setTotal(rs.getInt("total"));
        t.setQuality(rs.getInt("quality"));
        t.setTookMs(rs.getLong("took_ms"));
        return t;
    }

    @Override
    public List<Timetable> findAll() {
        List<Timetable> out = new ArrayList<Timetable>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(SELECT + " ORDER BY id DESC"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public Timetable findById(long id) {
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
    public Timetable findPublished() {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE status = 'PUBLISHED' ORDER BY id DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? map(rs) : null;
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public List<Entry> entries(long timetableId) {
        String sql = "SELECT e.id, e.timetable_id, e.offering_id, e.room_id, e.day_no, e.start_period, e.block_length,"
                + " c.id AS cid, c.code, c.name AS cname, c.short_name, c.color, c.room_type,"
                + " s.id AS sid, s.name AS sname, s.department_id AS sdept, s.strength,"
                + " o.batch, o.parallel_group, o.group_size, f.id AS fid, f.name AS fname,"
                + " r.code AS rcode, b.name AS bname, fl.name AS flname"
                + " FROM schedule_entries e JOIN offerings o ON o.id = e.offering_id JOIN courses c ON c.id = o.course_id"
                + " JOIN sections s ON s.id = o.section_id JOIN faculty f ON f.id = o.faculty_id JOIN rooms r ON r.id = e.room_id"
                + " JOIN floors fl ON fl.id = r.floor_id JOIN buildings b ON b.id = fl.building_id WHERE e.timetable_id = ? ORDER BY e.id";
        List<Entry> out = new ArrayList<Entry>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, timetableId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Entry e = new Entry();
                    e.setId(rs.getLong("id"));
                    e.setTimetableId(rs.getLong("timetable_id"));
                    e.setOfferingId(rs.getLong("offering_id"));
                    e.setDay(rs.getInt("day_no"));
                    e.setPeriod(rs.getInt("start_period"));
                    e.setLength(rs.getInt("block_length"));
                    e.setCourseId(rs.getLong("cid"));
                    e.setCourseCode(rs.getString("code"));
                    e.setCourseName(rs.getString("cname"));
                    e.setShortName(rs.getString("short_name"));
                    e.setColor(rs.getString("color"));
                    e.setCourseRoomType(rs.getString("room_type"));
                    e.setSectionId(rs.getLong("sid"));
                    e.setSection(rs.getString("sname"));
                    e.setSectionDeptId(rs.getLong("sdept"));
                    int groupSize = rs.getInt("group_size");
                    e.setSize(rs.wasNull() ? rs.getInt("strength") : groupSize);
                    e.setBatch(rs.getString("batch"));
                    e.setParallelGroup(rs.getString("parallel_group"));
                    e.setFacultyId(rs.getLong("fid"));
                    e.setFaculty(rs.getString("fname"));
                    e.setRoomId(rs.getLong("room_id"));
                    e.setRoom(rs.getString("rcode"));
                    e.setPlace(rs.getString("bname") + ", " + rs.getString("flname"));
                    out.add(e);
                }
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public long timetableOfEntry(long entryId) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT timetable_id FROM schedule_entries WHERE id = ?")) {
            ps.setLong(1, entryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : -1;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public long saveGenerated(Timetable t, List<Entry> entries) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO timetables (name, status, created_at, created_by, placed, total, quality, took_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, t.getName());
                    ps.setString(2, t.getStatus());
                    ps.setTimestamp(3, Timestamp.valueOf(t.getCreatedAt()));
                    ps.setString(4, t.getCreatedBy());
                    ps.setInt(5, t.getPlaced());
                    ps.setInt(6, t.getTotal());
                    ps.setInt(7, t.getQuality());
                    ps.setLong(8, t.getTookMs());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getLong(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO schedule_entries (timetable_id, offering_id, room_id, day_no, start_period, block_length) VALUES (?, ?, ?, ?, ?, ?)")) {
                    for (Entry e : entries) {
                        ps.setLong(1, id);
                        ps.setLong(2, e.getOfferingId());
                        ps.setLong(3, e.getRoomId());
                        ps.setInt(4, e.getDay());
                        ps.setInt(5, e.getPeriod());
                        ps.setInt(6, e.getLength());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
                t.setId(id);
                return id;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void updateEntries(List<Entry> moved) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement("UPDATE schedule_entries SET day_no = ?, start_period = ?, room_id = ? WHERE id = ?")) {
                for (Entry e : moved) {
                    ps.setInt(1, e.getDay());
                    ps.setInt(2, e.getPeriod());
                    ps.setLong(3, e.getRoomId());
                    ps.setLong(4, e.getId());
                    ps.executeUpdate();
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

    @Override
    public void publish(long id) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement archive = con.prepareStatement("UPDATE timetables SET status = 'ARCHIVED' WHERE status = 'PUBLISHED'");
                 PreparedStatement publish = con.prepareStatement("UPDATE timetables SET status = 'PUBLISHED' WHERE id = ?")) {
                archive.executeUpdate();
                publish.setLong(1, id);
                publish.executeUpdate();
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void delete(long id) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement entries = con.prepareStatement("DELETE FROM schedule_entries WHERE timetable_id = ?");
                 PreparedStatement tt = con.prepareStatement("DELETE FROM timetables WHERE id = ?")) {
                entries.setLong(1, id);
                entries.executeUpdate();
                tt.setLong(1, id);
                tt.executeUpdate();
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
