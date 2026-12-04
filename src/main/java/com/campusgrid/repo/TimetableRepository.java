package com.campusgrid.repo;

import com.campusgrid.model.Timetable;
import com.campusgrid.model.TimetableStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findAllByOrderByIdDesc();

    List<Timetable> findByStatus(TimetableStatus status);

    Optional<Timetable> findFirstByStatusOrderByIdDesc(TimetableStatus status);

    /** Row lock so two editors cannot create a clash by moving classes at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Timetable t where t.id = :id")
    Optional<Timetable> lockById(@Param("id") Long id);
}
