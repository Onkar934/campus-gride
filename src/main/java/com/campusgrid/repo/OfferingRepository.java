package com.campusgrid.repo;

import com.campusgrid.model.Offering;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferingRepository extends JpaRepository<Offering, Long> {
    @Query("""
            select o from Offering o join fetch o.section s join fetch o.course c
              join fetch c.department join fetch o.faculty
            order by s.name, c.code""")
    List<Offering> findAllFull();
}
