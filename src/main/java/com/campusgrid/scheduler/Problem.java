package com.campusgrid.scheduler;

import java.util.List;

/**
 * Plain-Java description of one scheduling problem. It knows nothing about JPA or Spring, which keeps the
 * algorithm unit-testable. Sections, faculty and rooms are referred to by list position.
 *
 * @param breakAfter   breakAfter[p] is true when a break follows period p
 * @param blocked      blocked[faculty][day][period] is true when that teacher is unavailable
 * @param maxPerDay    teaching-period limit per day for each teacher
 */
public record Problem(int days, int periods, boolean[] breakAfter, int sections, boolean[][][] blocked,
                      int[] maxPerDay, List<RoomSpec> rooms, List<Session> sessions) {

    public record RoomSpec(String type, int capacity, int floor) {}

    /** One teacher with one group of students in one room. */
    public record Part(int faculty, int strength, String roomType) {}

    /**
     * One slot of a section's week. It has several parts when batches or electives run side by side: they share
     * the time but need different teachers and rooms.
     *
     * @param fixed null, or {day, period, room of part 0, room of part 1, ...} to pin the session
     */
    public record Session(int course, int section, List<Part> parts, int length, int[] fixed) {
        /** An ordinary class for the whole section. */
        public Session(int course, int section, int faculty, int strength, String roomType, int length) {
            this(course, section, List.of(new Part(faculty, strength, roomType)), length, null);
        }
    }

    /** True when a block starting at p fits in the day without running across a break. */
    public boolean fits(int p, int length) {
        if (p + length > periods) return false;
        for (int i = p; i < p + length - 1; i++) if (breakAfter[i]) return false;
        return true;
    }
}
