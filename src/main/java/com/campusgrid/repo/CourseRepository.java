package com.campusgrid.repo;

import com.campusgrid.model.Course;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Query("select c from Course c join fetch c.department order by c.code")
    List<Course> findAllFull();
}
