package com.campusgrid.model;

/** Fine-grained actions. A {@link Role} is a set of these, editable at runtime by an administrator. */
public enum Permission {
    TIMETABLE_VIEW_OWN("View own timetable", "Timetable"),
    TIMETABLE_VIEW_ALL("View every timetable", "Timetable"),
    TIMETABLE_GENERATE("Generate and delete drafts", "Timetable"),
    TIMETABLE_EDIT("Move classes", "Timetable"),
    TIMETABLE_PUBLISH("Publish a timetable", "Timetable"),
    REPORT_EXPORT("Export to CSV", "Timetable"),
    FLOORPLAN_VIEW("View floor plan", "Campus"),
    FLOORPLAN_EDIT("Edit floor layout", "Campus"),
    AVAILABILITY_EDIT_OWN("Set own availability", "Campus"),
    MASTER_MANAGE("Manage academic data", "Administration"),
    USER_MANAGE("Manage users", "Administration"),
    ROLE_MANAGE("Manage roles and permissions", "Administration"),
    AUDIT_VIEW("View audit log", "Administration");

    private final String label;
    private final String group;

    Permission(String label, String group) {
        this.label = label;
        this.group = group;
    }

    public String getLabel() { return label; }
    public String getGroup() { return group; }
}
