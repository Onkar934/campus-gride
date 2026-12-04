package com.campusgrid.repo;

import com.campusgrid.model.Unavailability;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnavailabilityRepository extends JpaRepository<Unavailability, Long> {
    List<Unavailability> findByFaculty_Id(Long facultyId);

    @Modifying
    @Query("delete from Unavailability u where u.faculty.id = :id")
    void deleteForFaculty(@Param("id") Long id);
}
