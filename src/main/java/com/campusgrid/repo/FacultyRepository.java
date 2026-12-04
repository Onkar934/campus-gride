package com.campusgrid.repo;

import com.campusgrid.model.Faculty;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {
    @Query("select f from Faculty f join fetch f.department order by f.name")
    List<Faculty> findAllFull();
}
