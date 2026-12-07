package com.campusgrid.model;

import java.util.ArrayList;
import java.util.List;

/** The kinds of room. Only teaching rooms may be used by the generator. */
public class RoomTypes {
    /** {name, label, teaching} */
    public static final String[][] ALL = {
        {"LECTURE", "Lecture hall", "true"},
        {"COMPUTER_LAB", "Computer lab", "true"},
        {"ELECTRONICS_LAB", "Electronics lab", "true"},
        {"MECHANICAL_LAB", "Mechanical lab", "true"},
        {"SEMINAR", "Seminar hall", "false"},
        {"OFFICE", "Office", "false"},
        {"LIBRARY", "Library", "false"},
        {"CAFETERIA", "Cafeteria", "false"},
        {"WASHROOM", "Washroom", "false"},
        {"STAIRS", "Stairs / lift", "false"},
        {"CORRIDOR", "Corridor", "false"}
    };

    public static boolean exists(String name) {
        for (String[] t : ALL) if (t[0].equals(name)) return true;
        return false;
    }

    public static boolean isTeaching(String name) {
        for (String[] t : ALL) if (t[0].equals(name)) return t[2].equals("true");
        return false;
    }

    public static String label(String name) {
        for (String[] t : ALL) if (t[0].equals(name)) return t[1];
        return name;
    }

    /** For the JSP: one small object per type. */
    public static class Type {
        private final String name;
        private final String label;
        private final boolean teaching;

        Type(String name, String label, boolean teaching) {
            this.name = name;
            this.label = label;
            this.teaching = teaching;
        }

        public String getName() { return name; }
        public String getLabel() { return label; }
        public boolean isTeaching() { return teaching; }
    }

    public static List<Type> list() {
        List<Type> out = new ArrayList<Type>();
        for (String[] t : ALL) out.add(new Type(t[0], t[1], t[2].equals("true")));
        return out;
    }
}
