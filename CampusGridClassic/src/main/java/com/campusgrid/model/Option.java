package com.campusgrid.model;

/** An id with the text shown in a drop-down. */
public class Option {
    private final long id;
    private final String label;
    private String program;
    private String semester;
    private String division;

    public Option(long id, String label) {
        this.id = id;
        this.label = label;
    }

    public long getId() { return id; }
    public String getLabel() { return label; }
    public String getProgram() { return program; }
    public void setProgram(String program) { this.program = program; }
    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
}
