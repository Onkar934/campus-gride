package com.campusgrid.repo;

import com.campusgrid.model.Floor;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FloorRepository extends JpaRepository<Floor, Long> {
    @Query("select f from Floor f join fetch f.building b order by b.code, f.level")
    List<Floor> findAllOrdered();
}
