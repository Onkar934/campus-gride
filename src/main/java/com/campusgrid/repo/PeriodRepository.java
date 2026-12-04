package com.campusgrid.repo;

import com.campusgrid.model.Period;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PeriodRepository extends JpaRepository<Period, Long> {
    List<Period> findAllByOrderByOrdinalNo();
}
