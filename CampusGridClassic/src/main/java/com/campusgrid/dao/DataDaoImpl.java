package com.campusgrid.dao;

import com.campusgrid.model.Faculty;
import com.campusgrid.model.Offering;
import com.campusgrid.model.Option;
import com.campusgrid.model.Period;
import com.campusgrid.model.Room;
import com.campusgrid.model.Section;
import com.campusgrid.model.Unavailability;
import com.campusgrid.util.DBConnection;
import com.campusgrid.util.Sql;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DataDaoImpl implements DataDao {

    @Override
    public List<Period> periods() {
        List<Period> out = new ArrayList<Period>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, ordinal_no, label, start_time, end_time, break_after FROM periods ORDER BY ordinal_no");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Period p = new Period();
                p.setId(rs.getLong("id"));
                p.setOrdinalNo(rs.getInt("ordinal_no"));
                p.setLabel(rs.getString("label"));
                p.setStartTime(rs.getString("start_time"));
                p.setEndTime(rs.getString("end_time"));
                p.setBreakAfter(rs.getString("break_after"));
                out.add(p);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    private static final String ROOMS = "SELECT r.id, r.code, r.name, r.type, r.capacity, r.floor_id, r.pos_x, r.pos_y, r.width, r.height, fl.name AS floor_name, b.name AS building_name"
            + " FROM rooms r JOIN floors fl ON fl.id = r.floor_id JOIN buildings b ON b.id = fl.building_id";

    private Room mapRoom(ResultSet rs) throws SQLException {
        Room r = new Room();
        r.setId(rs.getLong("id"));
        r.setCode(rs.getString("code"));
        r.setName(rs.getString("name"));
        r.setType(rs.getString("type"));
        r.setCapacity(rs.getInt("capacity"));
        r.setFloorId(rs.getLong("floor_id"));
        r.setFloorName(rs.getString("floor_name"));
        r.setBuildingName(rs.getString("building_name"));
        r.setPosX(rs.getInt("pos_x"));
        r.setPosY(rs.getInt("pos_y"));
        r.setWidth(rs.getInt("width"));
        r.setHeight(rs.getInt("height"));
        return r;
    }

    @Override
    public List<Room> rooms() {
        List<Room> out = new ArrayList<Room>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(ROOMS + " ORDER BY r.id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(mapRoom(rs));
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public Room room(long id) {
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(ROOMS + " WHERE r.id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRoom(rs) : null;
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public List<Faculty> faculty() {
        List<Faculty> out = new ArrayList<Faculty>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT id, code, name, department_id, max_per_day, max_per_week FROM faculty ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Faculty f = new Faculty();
                f.setId(rs.getLong("id"));
                f.setCode(rs.getString("code"));
                f.setName(rs.getString("name"));
                f.setDepartmentId(rs.getLong("department_id"));
                f.setMaxPerDay(rs.getInt("max_per_day"));
                f.setMaxPerWeek(rs.getInt("max_per_week"));
                out.add(f);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public List<Section> sections() {
        List<Section> out = new ArrayList<Section>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT s.id, s.name, s.department_id, d.name AS dname, s.semester, s.strength, s.division"
                     + " FROM sections s JOIN departments d ON d.id = s.department_id ORDER BY s.id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Section s = new Section();
                s.setId(rs.getLong("id"));
                s.setName(rs.getString("name"));
                s.setDepartmentId(rs.getLong("department_id"));
                s.setDepartmentName(rs.getString("dname"));
                s.setSemester(rs.getInt("semester"));
                s.setStrength(rs.getInt("strength"));
                s.setDivision(rs.getString("division"));
                out.add(s);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public List<Offering> offerings() {
        String sql = "SELECT o.id, o.batch, o.parallel_group, o.group_size, s.id AS sid, s.name AS sname, s.department_id AS sdept, s.strength,"
                + " c.id AS cid, c.code, c.name AS cname, c.short_name, c.color, c.sessions_per_week, c.block_length, c.room_type,"
                + " f.id AS fid, f.name AS fname"
                + " FROM offerings o JOIN sections s ON s.id = o.section_id JOIN courses c ON c.id = o.course_id JOIN faculty f ON f.id = o.faculty_id ORDER BY o.id";
        List<Offering> out = new ArrayList<Offering>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Offering o = new Offering();
                o.setId(rs.getLong("id"));
                o.setBatch(rs.getString("batch"));
                o.setParallelGroup(rs.getString("parallel_group"));
                o.setGroupSize(Sql.intOrNull(rs, "group_size"));
                o.setSectionId(rs.getLong("sid"));
                o.setSectionName(rs.getString("sname"));
                o.setSectionDeptId(rs.getLong("sdept"));
                o.setSectionStrength(rs.getInt("strength"));
                o.setCourseId(rs.getLong("cid"));
                o.setCourseCode(rs.getString("code"));
                o.setCourseName(rs.getString("cname"));
                o.setShortName(rs.getString("short_name"));
                o.setColor(rs.getString("color"));
                o.setSessionsPerWeek(rs.getInt("sessions_per_week"));
                o.setBlockLength(rs.getInt("block_length"));
                o.setRoomType(rs.getString("room_type"));
                o.setFacultyId(rs.getLong("fid"));
                o.setFacultyName(rs.getString("fname"));
                out.add(o);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public List<Unavailability> unavailability() {
        return unavailabilityWhere(null);
    }

    @Override
    public List<Unavailability> unavailabilityOf(long facultyId) {
        return unavailabilityWhere(Long.valueOf(facultyId));
    }

    private List<Unavailability> unavailabilityWhere(Long facultyId) {
        List<Unavailability> out = new ArrayList<Unavailability>();
        String sql = "SELECT faculty_id, day_no, period_no FROM faculty_unavailability" + (facultyId == null ? "" : " WHERE faculty_id = ?") + " ORDER BY id";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (facultyId != null) ps.setLong(1, facultyId.longValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Unavailability(rs.getLong(1), rs.getInt(2), rs.getInt(3)));
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public void replaceUnavailability(long facultyId, List<Unavailability> slots) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement del = con.prepareStatement("DELETE FROM faculty_unavailability WHERE faculty_id = ?");
                 PreparedStatement ins = con.prepareStatement("INSERT INTO faculty_unavailability (faculty_id, day_no, period_no) VALUES (?, ?, ?)")) {
                del.setLong(1, facultyId);
                del.executeUpdate();
                for (Unavailability u : slots) {
                    ins.setLong(1, facultyId);
                    ins.setInt(2, u.getDay());
                    ins.setInt(3, u.getPeriod());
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

    @Override
    public List<String[]> floors() {
        List<String[]> out = new ArrayList<String[]>();
        String sql = "SELECT fl.id, b.name AS bname, fl.name, fl.level_no FROM floors fl JOIN buildings b ON b.id = fl.building_id ORDER BY b.id, fl.level_no";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new String[] {rs.getString("id"), rs.getString("bname"), rs.getString("name"), rs.getString("level_no")});
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public List<Option> departments() {
        List<Option> out = new ArrayList<Option>();
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement("SELECT id, name FROM departments ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new Option(rs.getLong(1), rs.getString(2)));
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
        return out;
    }

    @Override
    public int count(String table) {
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }

    @Override
    public void saveBoxes(List<long[]> boxes) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement("UPDATE rooms SET pos_x = ?, pos_y = ?, width = ?, height = ? WHERE id = ?")) {
                for (long[] b : boxes) {
                    ps.setInt(1, (int) b[1]);
                    ps.setInt(2, (int) b[2]);
                    ps.setInt(3, (int) b[3]);
                    ps.setInt(4, (int) b[4]);
                    ps.setLong(5, b[0]);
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
    public long insertRoom(String code, String name, String type, int capacity, long floorId, int x, int y, int w, int h) {
        String sql = "INSERT INTO rooms (code, name, type, capacity, floor_id, pos_x, pos_y, width, height) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection(); PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.setInt(4, capacity);
            ps.setLong(5, floorId);
            ps.setInt(6, x);
            ps.setInt(7, y);
            ps.setInt(8, w);
            ps.setInt(9, h);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw Sql.fail(e);
        }
    }
}
