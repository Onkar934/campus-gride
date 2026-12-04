package com.campusgrid.repo;

import com.campusgrid.model.ScheduleEntry;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduleEntryRepository extends JpaRepository<ScheduleEntry, Long> {
    @Query("""
            select e from ScheduleEntry e
              join fetch e.room r join fetch r.floor f join fetch f.building
              join fetch e.offering o join fetch o.section s join fetch s.department
              join fetch o.course c join fetch c.department join fetch o.faculty
            where e.timetable.id = :tt order by e.day, e.startPeriod""")
    List<ScheduleEntry> findFull(@Param("tt") Long timetableId);

    @Query("select e.timetable.id from ScheduleEntry e where e.id = :id")
    Long timetableIdOf(@Param("id") Long entryId);

    @Modifying
    @Query("delete from ScheduleEntry e where e.timetable.id = :tt")
    void deleteForTimetable(@Param("tt") Long timetableId);
}
