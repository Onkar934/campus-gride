package com.campusgrid.model;

public class Unavailability {
    private final long facultyId;
    private final int day;
    private final int period;

    public Unavailability(long facultyId, int day, int period) {
        this.facultyId = facultyId;
        this.day = day;
        this.period = period;
    }

    public long getFacultyId() { return facultyId; }
    public int getDay() { return day; }
    public int getPeriod() { return period; }
}
