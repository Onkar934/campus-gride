package com.campusgrid.solver;

import java.util.ArrayList;
import java.util.List;

/**
 * Plain-Java description of one scheduling problem. It knows nothing about the database, which keeps the
 * algorithm separate and testable. Sections, faculty and rooms are referred to by list position.
 */
public class Problem {
    private final int days;
    private final int periods;
    /** breakAfter[p] is true when a break follows period p. */
    private final boolean[] breakAfter;
    private final int sections;
    /** blocked[faculty][day][period] is true when that teacher is unavailable. */
    private final boolean[][][] blocked;
    /** Teaching-period limit per day for each teacher. */
    private final int[] maxPerDay;
    private final List<RoomSpec> rooms;
    private final List<Session> sessions;

    public Problem(int days, int periods, boolean[] breakAfter, int sections, boolean[][][] blocked, int[] maxPerDay,
                   List<RoomSpec> rooms, List<Session> sessions) {
        this.days = days;
        this.periods = periods;
        this.breakAfter = breakAfter;
        this.sections = sections;
        this.blocked = blocked;
        this.maxPerDay = maxPerDay;
        this.rooms = rooms;
        this.sessions = sessions;
    }

    public int days() { return days; }
    public int periods() { return periods; }
    public boolean[] breakAfter() { return breakAfter; }
    public int sections() { return sections; }
    public boolean[][][] blocked() { return blocked; }
    public int[] maxPerDay() { return maxPerDay; }
    public List<RoomSpec> rooms() { return rooms; }
    public List<Session> sessions() { return sessions; }

    public static class RoomSpec {
        private final String type;
        private final int capacity;
        private final int floor;

        public RoomSpec(String type, int capacity, int floor) {
            this.type = type;
            this.capacity = capacity;
            this.floor = floor;
        }

        public String type() { return type; }
        public int capacity() { return capacity; }
        public int floor() { return floor; }
    }

    /** One teacher with one group of students in one room. */
    public static class Part {
        private final int faculty;
        private final int strength;
        private final String roomType;

        public Part(int faculty, int strength, String roomType) {
            this.faculty = faculty;
            this.strength = strength;
            this.roomType = roomType;
        }

        public int faculty() { return faculty; }
        public int strength() { return strength; }
        public String roomType() { return roomType; }
    }

    /**
     * One slot of a section's week. It has several parts when batches or electives run side by side: they share
     * the time but need different teachers and rooms. fixed is null, or {day, period, room of part 0, room of part 1, ...}
     * to pin the session.
     */
    public static class Session {
        private final int course;
        private final int section;
        private final List<Part> parts;
        private final int length;
        private final int[] fixed;

        public Session(int course, int section, List<Part> parts, int length, int[] fixed) {
            this.course = course;
            this.section = section;
            this.parts = parts;
            this.length = length;
            this.fixed = fixed;
        }

        /** An ordinary class for the whole section. */
        public Session(int course, int section, int faculty, int strength, String roomType, int length) {
            this(course, section, singlePart(faculty, strength, roomType), length, null);
        }

        private static List<Part> singlePart(int faculty, int strength, String roomType) {
            List<Part> list = new ArrayList<Part>();
            list.add(new Part(faculty, strength, roomType));
            return list;
        }

        public int course() { return course; }
        public int section() { return section; }
        public List<Part> parts() { return parts; }
        public int length() { return length; }
        public int[] fixed() { return fixed; }
    }

    /** True when a block starting at p fits in the day without running across a break. */
    public boolean fits(int p, int length) {
        if (p + length > periods) return false;
        for (int i = p; i < p + length - 1; i++) if (breakAfter[i]) return false;
        return true;
    }
}
