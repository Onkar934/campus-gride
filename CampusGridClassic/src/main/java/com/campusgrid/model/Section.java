package com.campusgrid.model;

public class Section {
    private long id;
    private String name;
    private long departmentId;
    private String departmentName;
    private int semester;
    private int strength;
    private String division;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getDepartmentId() { return departmentId; }
    public void setDepartmentId(long departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public int getStrength() { return strength; }
    public void setStrength(int strength) { this.strength = strength; }
    public String getDivision() { return division; }
    public void setDivision(String division) { this.division = division; }
}
