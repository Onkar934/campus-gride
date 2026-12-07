package com.campusgrid.solver;

/**
 * Result arrays are indexed like the problem's sessions; day is -1 for a session that could not be placed.
 * rooms[session][part]; placed is the number of placed classes; quality is a 0-100 index of how well the soft
 * preferences are met.
 */
public class Solution {
    private final int[] day;
    private final int[] period;
    private final int[][] rooms;
    private final int placed;
    private final int quality;

    public Solution(int[] day, int[] period, int[][] rooms, int placed, int quality) {
        this.day = day;
        this.period = period;
        this.rooms = rooms;
        this.placed = placed;
        this.quality = quality;
    }

    public int[] day() { return day; }
    public int[] period() { return period; }
    public int[][] rooms() { return rooms; }
    public int placed() { return placed; }
    public int quality() { return quality; }
}
