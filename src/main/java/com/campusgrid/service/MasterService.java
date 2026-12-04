package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Create / read / update / delete for the academic data, addressed by type name ("courses", "rooms", ...). */
@Service
@RequiredArgsConstructor
@Transactional
public class MasterService {
    private final DepartmentRepository departments;
    private final BuildingRepository buildings;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final FacultyRepository faculty;
    private final SectionRepository sections;
    private final CourseRepository courses;
    private final OfferingRepository offerings;
    private final PeriodRepository periods;
    private final UnavailabilityRepository unavailability;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String type) {
        return switch (type) {
            case "departments" -> departments.findAll().stream().map(d -> row(d, "code", d.getCode(), "name", d.getName(), "color", d.getColor())).toList();
            case "buildings" -> buildings.findAll().stream().map(b -> row(b, "code", b.getCode(), "name", b.getName())).toList();
            case "floors" -> floors.findAllOrdered().stream().map(f -> row(f, "building", f.getBuilding().getId(), "level", f.getLevel(), "name", f.getName(),
                    "label", f.getBuilding().getCode() + " - " + f.getName())).toList();
            case "rooms" -> rooms.findAllFull().stream().map(r -> row(r, "code", r.getCode(), "name", r.getName(), "type", r.getType().name(),
                    "capacity", r.getCapacity(), "floor", r.getFloor().getId())).toList();
            case "faculty" -> faculty.findAllFull().stream().map(f -> row(f, "code", f.getCode(), "name", f.getName(), "department", f.getDepartment().getId(),
                    "maxPerDay", f.getMaxPerDay(), "maxPerWeek", f.getMaxPerWeek())).toList();
            case "sections" -> sections.findAllFull().stream().map(s -> row(s, "name", s.getName(), "department", s.getDepartment().getId(),
                    "semester", s.getSemester(), "division", s.getDivision(), "strength", s.getStrength())).toList();
            case "courses" -> courses.findAllFull().stream().map(c -> row(c, "code", c.getCode(), "name", c.getName(), "shortName", c.getShortName(), "color", c.getColor(), "department", c.getDepartment().getId(),
                    "sessionsPerWeek", c.getSessionsPerWeek(), "blockLength", c.getBlockLength(), "roomType", c.getRoomType().name())).toList();
            case "offerings" -> offerings.findAllFull().stream().map(o -> row(o, "section", o.getSection().getId(), "course", o.getCourse().getId(),
                    "faculty", o.getFaculty().getId(), "batch", o.getBatch(), "groupSize", o.getGroupSize(), "parallelGroup", o.getParallelGroup())).toList();
            case "periods" -> periods.findAllByOrderByOrdinalNo().stream().map(p -> row(p, "label", p.getLabel(), "startTime", p.getStartTime(),
                    "endTime", p.getEndTime(), "breakAfter", p.getBreakAfter())).toList();
            default -> throw new NotFoundException(type);
        };
    }

    public void save(String type, Long id, Map<String, Object> in) {
        switch (type) {
            case "departments" -> {
                Department d = get(departments, id, new Department());
                d.setCode(text(in, "code", 10));
                d.setName(text(in, "name", 80));
                d.setColor(color(in));
                departments.saveAndFlush(d);
            }
            case "buildings" -> {
                Building b = get(buildings, id, new Building());
                b.setCode(text(in, "code", 10));
                b.setName(text(in, "name", 80));
                buildings.saveAndFlush(b);
            }
            case "floors" -> {
                Floor f = get(floors, id, new Floor());
                f.setBuilding(ref(buildings, in, "building"));
                f.setLevel(number(in, "level", 0, 50));
                f.setName(text(in, "name", 60));
                floors.saveAndFlush(f);
            }
            case "rooms" -> {
                Room r = get(rooms, id, new Room());
                r.setCode(text(in, "code", 20));
                r.setName(text(in, "name", 60));
                r.setType(roomType(in, "type"));
                r.setCapacity(number(in, "capacity", 0, 2000));
                r.setFloor(ref(floors, in, "floor"));
                if (id == null) {
                    r.setPosX(420);
                    r.setPosY(220);
                    r.setWidth(160);
                    r.setHeight(120);
                }
                rooms.saveAndFlush(r);
            }
            case "faculty" -> {
                Faculty f = get(faculty, id, new Faculty());
                f.setCode(text(in, "code", 20));
                f.setName(text(in, "name", 80));
                f.setDepartment(ref(departments, in, "department"));
                f.setMaxPerDay(number(in, "maxPerDay", 1, 12));
                f.setMaxPerWeek(number(in, "maxPerWeek", 1, 60));
                faculty.saveAndFlush(f);
            }
            case "sections" -> {
                Section s = get(sections, id, new Section());
                s.setName(text(in, "name", 20));
                s.setDepartment(ref(departments, in, "department"));
                s.setSemester(number(in, "semester", 1, 12));
                s.setDivision(optional(in, "division", 10));
                s.setStrength(number(in, "strength", 1, 1000));
                sections.saveAndFlush(s);
            }
            case "courses" -> {
                Course c = get(courses, id, new Course());
                c.setCode(text(in, "code", 15));
                c.setName(text(in, "name", 80));
                c.setShortName(text(in, "shortName", 30));
                c.setColor(color(in));
                c.setDepartment(ref(departments, in, "department"));
                c.setSessionsPerWeek(number(in, "sessionsPerWeek", 1, 10));
                c.setBlockLength(number(in, "blockLength", 1, 4));
                RoomType t = roomType(in, "roomType");
                if (!t.isTeaching()) throw new IllegalArgumentException("Courses need a teaching room type");
                c.setRoomType(t);
                courses.saveAndFlush(c);
            }
            case "offerings" -> {
                Offering o = get(offerings, id, new Offering());
                o.setSection(ref(sections, in, "section"));
                o.setCourse(ref(courses, in, "course"));
                o.setFaculty(ref(faculty, in, "faculty"));
                o.setBatch(optional(in, "batch", 10));
                o.setParallelGroup(optional(in, "parallelGroup", 30));
                o.setGroupSize(optional(in, "groupSize", 5) == null ? null : number(in, "groupSize", 1, 1000));
                // SQL unique keys ignore NULL, so "whole section" duplicates are caught here
                for (Offering x : offerings.findAllFull()) {
                    if (!x.getId().equals(id) && x.getSection().getId().equals(o.getSection().getId()) && x.getCourse().getId().equals(o.getCourse().getId())
                            && Objects.equals(x.getBatch(), o.getBatch())) throw new IllegalArgumentException("This section already has that course for the same batch");
                }
                offerings.saveAndFlush(o);
            }
            case "periods" -> {
                if (id == null) throw new IllegalArgumentException("The number of periods is fixed; edit an existing one");
                Period p = get(periods, id, null);
                p.setLabel(text(in, "label", 10));
                p.setStartTime(time(in, "startTime"));
                p.setEndTime(time(in, "endTime"));
                if (p.getStartTime().compareTo(p.getEndTime()) >= 0) throw new IllegalArgumentException("A period must end after it starts");
                p.setBreakAfter(optional(in, "breakAfter", 30));
                periods.saveAndFlush(p);
            }
            default -> throw new NotFoundException(type);
        }
        audit.log(id == null ? "CREATE" : "UPDATE", type + " " + (id == null ? "" : id + " ") + in);
    }

    public void delete(String type, Long id) {
        JpaRepository<? extends BaseEntity, Long> repo = switch (type) {
            case "departments" -> departments;
            case "buildings" -> buildings;
            case "floors" -> floors;
            case "rooms" -> rooms;
            case "faculty" -> faculty;
            case "sections" -> sections;
            case "courses" -> courses;
            case "offerings" -> offerings;
            default -> throw new IllegalArgumentException(type + " cannot be deleted");
        };
        if (!repo.existsById(id)) throw new NotFoundException(type);
        if (type.equals("faculty")) unavailability.deleteForFaculty(id);
        repo.deleteById(id);
        repo.flush(); // a row still in use fails here with a foreign key error, reported as 409
        audit.log("DELETE", type + " " + id);
    }

    private static Map<String, Object> row(BaseEntity e, Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static <T> T get(JpaRepository<T, Long> repo, Long id, T fresh) {
        return id == null ? fresh : repo.findById(id).orElseThrow(() -> new NotFoundException("Record"));
    }

    private static <T> T ref(JpaRepository<T, Long> repo, Map<String, Object> in, String key) {
        try {
            return repo.findById(Long.valueOf(String.valueOf(in.get(key)))).orElseThrow(() -> new IllegalArgumentException("Unknown " + key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Choose a " + key);
        }
    }

    private static String text(Map<String, Object> in, String key, int max) {
        Object v = in.get(key);
        if (v == null || v.toString().isBlank()) throw new IllegalArgumentException(key + " is required");
        String s = v.toString().trim();
        if (s.length() > max) throw new IllegalArgumentException(key + " is longer than " + max + " characters");
        return s;
    }

    private static String optional(Map<String, Object> in, String key, int max) {
        Object v = in.get(key);
        return v == null || v.toString().isBlank() ? null : text(in, key, max);
    }

    private static String color(Map<String, Object> in) {
        String c = text(in, "color", 9);
        if (!c.matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Color must look like #1a2b3c");
        return c;
    }

    private static int number(Map<String, Object> in, String key, int lo, int hi) {
        try {
            int n = Integer.parseInt(String.valueOf(in.get(key)));
            if (n >= lo && n <= hi) return n;
        } catch (NumberFormatException ignored) {
            // falls through to the same message
        }
        throw new IllegalArgumentException(key + " must be a number from " + lo + " to " + hi);
    }

    private static RoomType roomType(Map<String, Object> in, String key) {
        try {
            return RoomType.valueOf(String.valueOf(in.get(key)));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Choose a room type");
        }
    }

    private static String time(Map<String, Object> in, String key) {
        try {
            return LocalTime.parse(text(in, key, 5)).toString();
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(key + " must look like 09:00");
        }
    }
}
