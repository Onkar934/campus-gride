package com.campusgrid.model;

import java.util.HashMap;
import java.util.Map;

/** Describes one kind of academic data (courses, rooms, ...): its table and the fields a form may set. */
public class MasterType {
    public static final String TEXT = "TEXT";
    public static final String OPT_TEXT = "OPT_TEXT";
    public static final String NUM = "NUM";
    public static final String OPT_NUM = "OPT_NUM";
    public static final String COLOR = "COLOR";
    public static final String TIME = "TIME";
    public static final String ROOMTYPE = "ROOMTYPE";
    public static final String REF = "REF";

    /** key is the name the browser uses, column the name in MySQL. */
    public static class Field {
        public final String key;
        public final String column;
        public final String kind;
        public final int a;
        public final int b;
        public final String refTable;

        Field(String key, String column, String kind, int a, int b, String refTable) {
            this.key = key;
            this.column = column;
            this.kind = kind;
            this.a = a;
            this.b = b;
            this.refTable = refTable;
        }
    }

    public final String name;
    public final String table;
    public final Field[] fields;

    private MasterType(String name, String table, Field... fields) {
        this.name = name;
        this.table = table;
        this.fields = fields;
    }

    private static Field text(String key, String col, int max) { return new Field(key, col, TEXT, 0, max, null); }
    private static Field opt(String key, String col, int max) { return new Field(key, col, OPT_TEXT, 0, max, null); }
    private static Field num(String key, String col, int lo, int hi) { return new Field(key, col, NUM, lo, hi, null); }
    private static Field optNum(String key, String col, int lo, int hi) { return new Field(key, col, OPT_NUM, lo, hi, null); }
    private static Field color() { return new Field("color", "color", COLOR, 0, 9, null); }
    private static Field time(String key, String col) { return new Field(key, col, TIME, 0, 5, null); }
    private static Field type(String key, String col) { return new Field(key, col, ROOMTYPE, 0, 0, null); }
    private static Field ref(String key, String col, String table) { return new Field(key, col, REF, 0, 0, table); }

    private static final Map<String, MasterType> ALL = new HashMap<String, MasterType>();

    static {
        add(new MasterType("departments", "departments", text("code", "code", 10), text("name", "name", 80), color()));
        add(new MasterType("buildings", "buildings", text("code", "code", 10), text("name", "name", 80)));
        add(new MasterType("floors", "floors", ref("building", "building_id", "buildings"), num("level", "level_no", 0, 50), text("name", "name", 60)));
        add(new MasterType("rooms", "rooms", text("code", "code", 20), text("name", "name", 60), type("type", "type"),
                num("capacity", "capacity", 0, 2000), ref("floor", "floor_id", "floors")));
        add(new MasterType("faculty", "faculty", text("code", "code", 20), text("name", "name", 80), ref("department", "department_id", "departments"),
                num("maxPerDay", "max_per_day", 1, 12), num("maxPerWeek", "max_per_week", 1, 60)));
        add(new MasterType("sections", "sections", text("name", "name", 20), ref("department", "department_id", "departments"),
                num("semester", "semester", 1, 12), opt("division", "division", 10), num("strength", "strength", 1, 1000)));
        add(new MasterType("courses", "courses", text("code", "code", 15), text("name", "name", 80), text("shortName", "short_name", 30), color(),
                ref("department", "department_id", "departments"), num("sessionsPerWeek", "sessions_per_week", 1, 10),
                num("blockLength", "block_length", 1, 4), type("roomType", "room_type")));
        add(new MasterType("offerings", "offerings", ref("section", "section_id", "sections"), ref("course", "course_id", "courses"),
                ref("faculty", "faculty_id", "faculty"), opt("batch", "batch", 10), optNum("groupSize", "group_size", 1, 1000),
                opt("parallelGroup", "parallel_group", 30)));
        add(new MasterType("periods", "periods", text("label", "label", 10), time("startTime", "start_time"), time("endTime", "end_time"),
                opt("breakAfter", "break_after", 30)));
    }

    private static void add(MasterType t) {
        ALL.put(t.name, t);
    }

    /** The type with this name, or null. */
    public static MasterType of(String name) {
        return ALL.get(name);
    }
}
