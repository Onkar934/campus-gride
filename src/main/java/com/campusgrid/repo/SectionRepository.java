package com.campusgrid.repo;

import com.campusgrid.model.Section;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SectionRepository extends JpaRepository<Section, Long> {
    @Query("select s from Section s join fetch s.department order by s.name")
    List<Section> findAllFull();
}
