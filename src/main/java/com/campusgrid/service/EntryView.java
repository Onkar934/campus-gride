package com.campusgrid.service;

import com.campusgrid.model.*;

/** One class as sent to the browser and to the CSV export. */
public record EntryView(Long id, int day, int period, int length, String courseCode, String courseName, String shortName, Long courseId,
                        String color, Long sectionId, String section, Long sectionDeptId, String batch, String parallelGroup,
                        Long facultyId, String faculty, Long roomId, String room, String place) {

    public static EntryView of(ScheduleEntry e) {
        Offering o = e.getOffering();
        Course c = o.getCourse();
        Room r = e.getRoom();
        return new EntryView(e.getId(), e.getDay(), e.getStartPeriod(), e.getLength(), c.getCode(), c.getName(), c.getShortName(), c.getId(),
                c.getColor(), o.getSection().getId(), o.getSection().getName(), o.getSection().getDepartment().getId(), o.getBatch(),
                o.getParallelGroup(), o.getFaculty().getId(), o.getFaculty().getName(), r.getId(), r.getCode(),
                r.getFloor().getBuilding().getName() + ", " + r.getFloor().getName());
    }
}
