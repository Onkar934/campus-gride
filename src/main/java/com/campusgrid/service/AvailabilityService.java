package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.AccessService;
import java.util.HashSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AvailabilityService {
    private final UnavailabilityRepository repo;
    private final FacultyRepository faculty;
    private final PeriodRepository periods;
    private final AccessService access;
    private final AuditService audit;

    public record Slot(int day, int period) {}

    @Transactional(readOnly = true)
    public List<Slot> get(Long facultyId) {
        access.requireAvailabilityEdit(facultyId);
        return repo.findByFaculty_Id(facultyId).stream().map(u -> new Slot(u.getDay(), u.getPeriod())).toList();
    }

    public void set(Long facultyId, List<Slot> blocked) {
        access.requireAvailabilityEdit(facultyId);
        Faculty f = faculty.findById(facultyId).orElseThrow(() -> new NotFoundException("Faculty"));
        long periodCount = periods.count();
        repo.deleteForFaculty(facultyId);
        for (Slot s : new HashSet<>(blocked)) {
            if (s.day() < 0 || s.day() >= Clock.DAYS.size() || s.period() < 0 || s.period() >= periodCount) throw new IllegalArgumentException("Unknown slot");
            Unavailability u = new Unavailability();
            u.setFaculty(f);
            u.setDay(s.day());
            u.setPeriod(s.period());
            repo.save(u);
        }
        audit.log("AVAILABILITY", f.getName() + ": " + blocked.size() + " blocked periods");
    }
}
