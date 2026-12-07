package com.campusgrid.dao;

import com.campusgrid.model.Faculty;
import com.campusgrid.model.Offering;
import com.campusgrid.model.Option;
import com.campusgrid.model.Period;
import com.campusgrid.model.Room;
import com.campusgrid.model.Section;
import com.campusgrid.model.Unavailability;
import java.util.List;

/** Reads the academic data and keeps the room boxes of the floor plan. */
public interface DataDao {
    List<Period> periods();

    List<Room> rooms();

    Room room(long id);

    List<Faculty> faculty();

    List<Section> sections();

    List<Offering> offerings();

    List<Unavailability> unavailability();

    List<Unavailability> unavailabilityOf(long facultyId);

    void replaceUnavailability(long facultyId, List<Unavailability> slots);

    /** Floors as options: id, "Building" and floor name. */
    List<String[]> floors();

    List<Option> departments();

    int count(String table);

    void saveBoxes(List<long[]> boxes);

    long insertRoom(String code, String name, String type, int capacity, long floorId, int x, int y, int w, int h);
}
