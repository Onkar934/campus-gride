package com.campusgrid.model;

public enum RoomType {
    LECTURE("Lecture hall", true),
    COMPUTER_LAB("Computer lab", true),
    ELECTRONICS_LAB("Electronics lab", true),
    MECHANICAL_LAB("Mechanical lab", true),
    SEMINAR("Seminar hall", false),
    OFFICE("Office", false),
    LIBRARY("Library", false),
    CAFETERIA("Cafeteria", false),
    WASHROOM("Washroom", false),
    STAIRS("Stairs / lift", false),
    CORRIDOR("Corridor", false);

    private final String label;
    private final boolean teaching;

    RoomType(String label, boolean teaching) {
        this.label = label;
        this.teaching = teaching;
    }

    public String getLabel() { return label; }
    /** Only teaching rooms may be used by the generator. */
    public boolean isTeaching() { return teaching; }
}
