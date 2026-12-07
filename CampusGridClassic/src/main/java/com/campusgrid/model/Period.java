package com.campusgrid.model;

public class Period {
    private long id;
    private int ordinalNo;
    private String label;
    private String startTime;
    private String endTime;
    private String breakAfter;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public int getOrdinalNo() { return ordinalNo; }
    public void setOrdinalNo(int ordinalNo) { this.ordinalNo = ordinalNo; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public String getBreakAfter() { return breakAfter; }
    public void setBreakAfter(String breakAfter) { this.breakAfter = breakAfter; }
}
