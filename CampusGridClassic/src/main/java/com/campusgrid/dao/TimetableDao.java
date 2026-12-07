package com.campusgrid.dao;

import com.campusgrid.model.Entry;
import com.campusgrid.model.Timetable;
import java.util.List;

public interface TimetableDao {
    List<Timetable> findAll();

    Timetable findById(long id);

    Timetable findPublished();

    /** Every class of a timetable with its course, section, teacher and room. */
    List<Entry> entries(long timetableId);

    /** The timetable a class belongs to, or -1. */
    long timetableOfEntry(long entryId);

    /** Saves the timetable and its classes together; returns the new id. */
    long saveGenerated(Timetable t, List<Entry> entries);

    /** Changes day, period and room of the given classes in one transaction. */
    void updateEntries(List<Entry> moved);

    /** Publishes one timetable and archives the previously published one. */
    void publish(long id);

    void delete(long id);
}
