package com.campusgrid.model;

import java.util.ArrayList;
import java.util.List;

/** Fine-grained actions. A role is a set of these, editable at runtime by an administrator. */
public class Permissions {
    public static final String TIMETABLE_VIEW_OWN = "TIMETABLE_VIEW_OWN";
    public static final String TIMETABLE_VIEW_ALL = "TIMETABLE_VIEW_ALL";
    public static final String TIMETABLE_GENERATE = "TIMETABLE_GENERATE";
    public static final String TIMETABLE_EDIT = "TIMETABLE_EDIT";
    public static final String TIMETABLE_PUBLISH = "TIMETABLE_PUBLISH";
    public static final String REPORT_EXPORT = "REPORT_EXPORT";
    public static final String FLOORPLAN_VIEW = "FLOORPLAN_VIEW";
    public static final String FLOORPLAN_EDIT = "FLOORPLAN_EDIT";
    public static final String AVAILABILITY_EDIT_OWN = "AVAILABILITY_EDIT_OWN";
    public static final String MASTER_MANAGE = "MASTER_MANAGE";
    public static final String USER_MANAGE = "USER_MANAGE";
    public static final String ROLE_MANAGE = "ROLE_MANAGE";
    public static final String AUDIT_VIEW = "AUDIT_VIEW";

    /** {name, label, group} in display order. */
    public static final String[][] ALL = {
        {TIMETABLE_VIEW_OWN, "View own timetable", "Timetable"},
        {TIMETABLE_VIEW_ALL, "View every timetable", "Timetable"},
        {TIMETABLE_GENERATE, "Generate and delete drafts", "Timetable"},
        {TIMETABLE_EDIT, "Move classes", "Timetable"},
        {TIMETABLE_PUBLISH, "Publish a timetable", "Timetable"},
        {REPORT_EXPORT, "Export to CSV", "Timetable"},
        {FLOORPLAN_VIEW, "View floor plan", "Campus"},
        {FLOORPLAN_EDIT, "Edit floor layout", "Campus"},
        {AVAILABILITY_EDIT_OWN, "Set own availability", "Campus"},
        {MASTER_MANAGE, "Manage academic data", "Administration"},
        {USER_MANAGE, "Manage users", "Administration"},
        {ROLE_MANAGE, "Manage roles and permissions", "Administration"},
        {AUDIT_VIEW, "View audit log", "Administration"}
    };

    /** One permission for the roles page. */
    public static class Item {
        private final String name;
        private final String label;

        Item(String name, String label) {
            this.name = name;
            this.label = label;
        }

        public String getName() { return name; }
        public String getLabel() { return label; }
    }

    /** Permissions grouped for display: group name to its permissions, in order. */
    public static java.util.Map<String, List<Item>> groups() {
        java.util.Map<String, List<Item>> out = new java.util.LinkedHashMap<String, List<Item>>();
        for (String[] p : ALL) {
            List<Item> list = out.get(p[2]);
            if (list == null) {
                list = new ArrayList<Item>();
                out.put(p[2], list);
            }
            list.add(new Item(p[0], p[1]));
        }
        return out;
    }

    public static boolean exists(String name) {
        for (String[] p : ALL) if (p[0].equals(name)) return true;
        return false;
    }

    public static List<String> names() {
        List<String> out = new ArrayList<String>();
        for (String[] p : ALL) out.add(p[0]);
        return out;
    }
}
