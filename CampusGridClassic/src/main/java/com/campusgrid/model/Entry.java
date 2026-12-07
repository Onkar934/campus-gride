package com.campusgrid.model;

import com.campusgrid.util.Json;
import java.util.Map;

/** One class placed in a timetable: when, where, who, and what it is. */
public class Entry implements Json.JsonSource {
    private long id;
    private long timetableId;
    private long offeringId;
    private int day;
    private int period;
    private int length;
    private long courseId;
    private String courseCode;
    private String courseName;
    private String shortName;
    private String color;
    private String courseRoomType;
    private long sectionId;
    private String section;
    private long sectionDeptId;
    private int size;
    private String batch;
    private String parallelGroup;
    private long facultyId;
    private String faculty;
    private long roomId;
    private String room;
    private String place;

    /** True when this class occupies the given period of the given day. */
    public boolean overlaps(int d, int p, int len) {
        return day == d && period < p + len && p < period + length;
    }

    public Map<String, Object> toJson() {
        return Json.map("id", id, "day", day, "period", period, "length", length, "courseCode", courseCode, "courseName", courseName,
                "shortName", shortName, "courseId", courseId, "color", color, "sectionId", sectionId, "section", section,
                "sectionDeptId", sectionDeptId, "batch", batch, "parallelGroup", parallelGroup, "facultyId", facultyId,
                "faculty", faculty, "roomId", roomId, "room", room, "place", place);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getTimetableId() { return timetableId; }
    public void setTimetableId(long timetableId) { this.timetableId = timetableId; }
    public long getOfferingId() { return offeringId; }
    public void setOfferingId(long offeringId) { this.offeringId = offeringId; }
    public int getDay() { return day; }
    public void setDay(int day) { this.day = day; }
    public int getPeriod() { return period; }
    public void setPeriod(int period) { this.period = period; }
    public int getLength() { return length; }
    public void setLength(int length) { this.length = length; }
    public long getCourseId() { return courseId; }
    public void setCourseId(long courseId) { this.courseId = courseId; }
    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getCourseRoomType() { return courseRoomType; }
    public void setCourseRoomType(String courseRoomType) { this.courseRoomType = courseRoomType; }
    public long getSectionId() { return sectionId; }
    public void setSectionId(long sectionId) { this.sectionId = sectionId; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public long getSectionDeptId() { return sectionDeptId; }
    public void setSectionDeptId(long sectionDeptId) { this.sectionDeptId = sectionDeptId; }
    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
    public String getBatch() { return batch; }
    public void setBatch(String batch) { this.batch = batch; }
    public String getParallelGroup() { return parallelGroup; }
    public void setParallelGroup(String parallelGroup) { this.parallelGroup = parallelGroup; }
    public long getFacultyId() { return facultyId; }
    public void setFacultyId(long facultyId) { this.facultyId = facultyId; }
    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }
    public long getRoomId() { return roomId; }
    public void setRoomId(long roomId) { this.roomId = roomId; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
}
