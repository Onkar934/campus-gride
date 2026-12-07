package com.campusgrid.model;

public class Faculty {
    private long id;
    private String code;
    private String name;
    private long departmentId;
    private int maxPerDay;
    private int maxPerWeek;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getDepartmentId() { return departmentId; }
    public void setDepartmentId(long departmentId) { this.departmentId = departmentId; }
    public int getMaxPerDay() { return maxPerDay; }
    public void setMaxPerDay(int maxPerDay) { this.maxPerDay = maxPerDay; }
    public int getMaxPerWeek() { return maxPerWeek; }
    public void setMaxPerWeek(int maxPerWeek) { this.maxPerWeek = maxPerWeek; }
}
