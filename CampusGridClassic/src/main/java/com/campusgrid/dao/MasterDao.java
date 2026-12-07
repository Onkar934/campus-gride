package com.campusgrid.dao;

import com.campusgrid.model.MasterType;
import java.util.List;
import java.util.Map;

/** Create, read, update and delete for any kind of academic data, described by a MasterType. */
public interface MasterDao {
    List<Map<String, Object>> list(MasterType type);

    /** values maps column names to values. */
    long insert(MasterType type, Map<String, Object> values);

    void update(MasterType type, long id, Map<String, Object> values);

    boolean exists(String table, long id);

    void delete(String table, long id);

    /** Removes a teacher's blocked periods (needed before the teacher can be deleted). */
    void deleteUnavailabilityOf(long facultyId);
}
