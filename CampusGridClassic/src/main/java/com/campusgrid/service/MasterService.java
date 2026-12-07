package com.campusgrid.service;

import com.campusgrid.dao.MasterDao;
import com.campusgrid.dao.MasterDaoImpl;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.MasterType;
import com.campusgrid.model.RoomTypes;
import com.campusgrid.util.NotFoundException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Create / read / update / delete for the academic data, addressed by type name ("courses", "rooms", ...). */
public class MasterService {
    private final MasterDao dao = new MasterDaoImpl();

    public List<Map<String, Object>> list(String typeName) {
        MasterType type = typeOf(typeName);
        List<Map<String, Object>> rows = dao.list(type);
        if (type.name.equals("floors")) {
            Map<Object, String> codes = new HashMap<Object, String>();
            for (Map<String, Object> b : dao.list(MasterType.of("buildings"))) codes.put(b.get("id"), String.valueOf(b.get("code")));
            for (Map<String, Object> row : rows) row.put("label", codes.get(row.get("building")) + " - " + row.get("name"));
        }
        return rows;
    }

    /** in holds the form values by key; id is null for a new record. */
    public void save(LoginUser u, String typeName, Long id, Map<String, String> in) {
        MasterType type = typeOf(typeName);
        if (type.name.equals("periods") && id == null) throw new IllegalArgumentException("The number of periods is fixed; edit an existing one");
        if (id != null && !dao.exists(type.table, id.longValue())) throw new NotFoundException("Record");

        Map<String, Object> values = new LinkedHashMap<String, Object>();
        for (MasterType.Field f : type.fields) values.put(f.column, read(f, in));

        if (type.name.equals("rooms") && id == null) {
            values.put("pos_x", Integer.valueOf(420));
            values.put("pos_y", Integer.valueOf(220));
            values.put("width", Integer.valueOf(160));
            values.put("height", Integer.valueOf(120));
        }
        if (type.name.equals("courses") && !RoomTypes.isTeaching((String) values.get("room_type"))) {
            throw new IllegalArgumentException("Courses need a teaching room type");
        }
        if (type.name.equals("periods") && ((String) values.get("start_time")).compareTo((String) values.get("end_time")) >= 0) {
            throw new IllegalArgumentException("A period must end after it starts");
        }
        if (type.name.equals("offerings")) {
            // SQL unique keys ignore NULL, so "whole section" duplicates are caught here
            for (Map<String, Object> x : dao.list(type)) {
                boolean sameRecord = id != null && ((Long) x.get("id")).longValue() == id.longValue();
                if (!sameRecord && x.get("section").equals(values.get("section_id")) && x.get("course").equals(values.get("course_id"))
                        && same(x.get("batch"), values.get("batch"))) {
                    throw new IllegalArgumentException("This section already has that course for the same batch");
                }
            }
        }
        if (id == null) dao.insert(type, values);
        else dao.update(type, id.longValue(), values);
        AuditService.log(u.getUsername(), id == null ? "CREATE" : "UPDATE", type.name + " " + (id == null ? "" : id + " ") + in);
    }

    public void delete(LoginUser u, String typeName, long id) {
        MasterType type = MasterType.of(typeName);
        if (type == null || type.name.equals("periods")) throw new IllegalArgumentException(typeName + " cannot be deleted");
        if (!dao.exists(type.table, id)) throw new NotFoundException(typeName);
        if (type.name.equals("faculty")) dao.deleteUnavailabilityOf(id);
        dao.delete(type.table, id); // a row still in use fails here with a foreign key error, reported as 409
        AuditService.log(u.getUsername(), "DELETE", typeName + " " + id);
    }

    private static MasterType typeOf(String name) {
        MasterType t = MasterType.of(name);
        if (t == null) throw new NotFoundException(name);
        return t;
    }

    private static boolean same(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    private Object read(MasterType.Field f, Map<String, String> in) {
        String raw = in.get(f.key);
        boolean blank = raw == null || raw.trim().isEmpty();
        if (f.kind.equals(MasterType.OPT_TEXT) || f.kind.equals(MasterType.OPT_NUM)) {
            if (blank) return null;
        } else if (blank) {
            if (f.kind.equals(MasterType.REF)) throw new IllegalArgumentException("Choose a " + f.key);
            throw new IllegalArgumentException(f.key + " is required");
        }
        String s = raw.trim();
        switch (f.kind) {
            case MasterType.TEXT:
            case MasterType.OPT_TEXT:
                return text(f.key, s, f.b);
            case MasterType.COLOR:
                if (s.length() > 9 || !s.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Color must look like #1a2b3c");
                return s;
            case MasterType.NUM:
            case MasterType.OPT_NUM:
                return Integer.valueOf(number(f.key, s, f.a, f.b));
            case MasterType.ROOMTYPE:
                if (!RoomTypes.exists(s)) throw new IllegalArgumentException("Choose a room type");
                return s;
            case MasterType.TIME:
                try {
                    return LocalTime.parse(s).toString();
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException(f.key + " must look like 09:00");
                }
            case MasterType.REF:
                try {
                    long ref = Long.parseLong(s);
                    if (!dao.exists(f.refTable, ref)) throw new IllegalArgumentException("Unknown " + f.key);
                    return Long.valueOf(ref);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Choose a " + f.key);
                }
            default:
                throw new IllegalStateException(f.kind);
        }
    }

    private static String text(String key, String s, int max) {
        if (s.length() > max) throw new IllegalArgumentException(key + " is longer than " + max + " characters");
        return s;
    }

    private static int number(String key, String s, int lo, int hi) {
        try {
            int n = Integer.parseInt(s);
            if (n >= lo && n <= hi) return n;
        } catch (NumberFormatException e) {
            // falls through to the same message
        }
        throw new IllegalArgumentException(key + " must be a number from " + lo + " to " + hi);
    }
}
