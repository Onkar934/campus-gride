package com.campusgrid.model;

/** One course taught to one section (or batch) by one teacher, with everything the generator needs. */
public class Offering {
    private long id;
    private long sectionId;
    private String sectionName;
    private long sectionDeptId;
    private int sectionStrength;
    private long courseId;
    private String courseCode;
    private String courseName;
    private String shortName;
    private String color;
    private int sessionsPerWeek;
    private int blockLength;
    private String roomType;
    private long facultyId;
    private String facultyName;
    private String batch;
    private String parallelGroup;
    private Integer groupSize;

    /** Students attending: the batch size, or the whole section. */
    public int size() {
        return groupSize == null ? sectionStrength : groupSize.intValue();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getSectionId() { return sectionId; }
    public void setSectionId(long sectionId) { this.sectionId = sectionId; }
    public String getSectionName() { return sectionName; }
    public void setSectionName(String sectionName) { this.sectionName = sectionName; }
    public long getSectionDeptId() { return sectionDeptId; }
    public void setSectionDeptId(long sectionDeptId) { this.sectionDeptId = sectionDeptId; }
    public int getSectionStrength() { return sectionStrength; }
    public void setSectionStrength(int sectionStrength) { this.sectionStrength = sectionStrength; }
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
    public int getSessionsPerWeek() { return sessionsPerWeek; }
    public void setSessionsPerWeek(int sessionsPerWeek) { this.sessionsPerWeek = sessionsPerWeek; }
    public int getBlockLength() { return blockLength; }
    public void setBlockLength(int blockLength) { this.blockLength = blockLength; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public long getFacultyId() { return facultyId; }
    public void setFacultyId(long facultyId) { this.facultyId = facultyId; }
    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }
    public String getBatch() { return batch; }
    public void setBatch(String batch) { this.batch = batch; }
    public String getParallelGroup() { return parallelGroup; }
    public void setParallelGroup(String parallelGroup) { this.parallelGroup = parallelGroup; }
    public Integer getGroupSize() { return groupSize; }
    public void setGroupSize(Integer groupSize) { this.groupSize = groupSize; }
}
