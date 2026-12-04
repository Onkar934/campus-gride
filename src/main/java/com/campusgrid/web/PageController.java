package com.campusgrid.web;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.AccessService;
import com.campusgrid.security.CampusUser;
import com.campusgrid.service.*;
import com.campusgrid.service.Clock;
import java.time.format.DateTimeFormatter;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;

/** Spring MVC controller: prepares the model and forwards to the JSP views. */
@Controller
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PageController {
    private static final Set<String> MASTER_TYPES =
            Set.of("departments", "buildings", "floors", "rooms", "faculty", "sections", "courses", "offerings", "periods");

    private final AccessService access;
    private final TimetableService timetables;
    private final FloorService floors;
    private final Clock clock;
    private final PeriodRepository periods;
    private final SectionRepository sections;
    private final FacultyRepository faculty;
    private final RoomRepository rooms;
    private final CourseRepository courses;
    private final DepartmentRepository departments;
    private final RoleRepository roles;
    private final AuditLogRepository auditLogs;

    public record Option(Long id, String label) {}
    public record SectionOption(Long id, String label, String program, String semester, String division) {}

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    @ModelAttribute("days")
    public List<String> days() {
        return Clock.DAYS;
    }

    @ModelAttribute("daysCsv")
    public String daysCsv() {
        return String.join(",", Clock.DAYS);
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String dashboard(Model m) {
        CampusUser u = access.user();
        Clock.Now now = clock.now();
        List<Period> ps = periods.findAllByOrderByOrdinalNo();
        List<EntryView> all = timetables.all(null);
        List<Room> teaching = rooms.findAll().stream().filter(r -> r.getType().isTeaching()).toList();

        int[][] used = new int[Clock.DAYS.size()][ps.size()];
        int usedTotal = 0;
        for (EntryView e : all) {
            for (int p = e.period(); p < Math.min(e.period() + e.length(), ps.size()); p++) {
                used[e.day()][p]++;
                usedTotal++;
            }
        }
        int slots = Math.max(1, teaching.size() * Clock.AUTO_DAYS * ps.size());
        List<EntryView> mine = all.stream().filter(e -> e.day() == now.day()
                && (e.facultyId().equals(u.getFacultyId()) || e.sectionId().equals(u.getSectionId()))).toList();

        m.addAttribute("me", u);
        m.addAttribute("now", now);
        m.addAttribute("periods", ps);
        m.addAttribute("published", timetables.resolve(null).orElse(null));
        m.addAttribute("hasOwn", u.getFacultyId() != null || u.getSectionId() != null);
        m.addAttribute("mine", mine);
        m.addAttribute("used", used);
        m.addAttribute("roomCount", teaching.size());
        m.addAttribute("utilisation", Math.round(100.0 * usedTotal / slots));
        m.addAttribute("sectionCount", sections.count());
        m.addAttribute("facultyCount", faculty.count());
        m.addAttribute("courseCount", courses.count());
        m.addAttribute("classCount", all.size());
        return "dashboard";
    }

    @GetMapping("/timetable")
    public String timetable(Model m) {
        CampusUser u = access.user();
        boolean viewAll = u.has(Permission.TIMETABLE_VIEW_ALL);
        m.addAttribute("me", u);
        m.addAttribute("periods", periods.findAllByOrderByOrdinalNo());
        m.addAttribute("timetables", timetables.visible());
        m.addAttribute("sections", sections.findAllFull().stream().filter(s -> viewAll || s.getId().equals(u.getSectionId()))
                .map(s -> new SectionOption(s.getId(), s.getName(), s.getDepartment().getName(), ROMAN[s.getSemester()], s.getDivision())).toList());
        m.addAttribute("faculty", faculty.findAllFull().stream().filter(f -> viewAll || f.getId().equals(u.getFacultyId()))
                .map(f -> new Option(f.getId(), f.getName())).toList());
        m.addAttribute("rooms", viewAll ? rooms.findAllFull().stream().filter(r -> r.getType().isTeaching())
                .map(r -> new Option(r.getId(), r.getCode())).toList() : List.of());
        return "timetable";
    }

    @GetMapping("/generate")
    public String generate(Model m) {
        m.addAttribute("timetables", timetables.visible());
        m.addAttribute("fmt", DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"));
        return "generate";
    }

    @GetMapping("/floorplan")
    public String floorplan(Model m) {
        m.addAttribute("floors", floors.floors());
        m.addAttribute("periods", periods.findAllByOrderByOrdinalNo());
        m.addAttribute("timetables", timetables.visible());
        m.addAttribute("now", clock.now());
        m.addAttribute("types", RoomType.values());
        return "floorplan";
    }

    @GetMapping("/manage/{type}")
    public String manage(@PathVariable String type, Model m) {
        if (!MASTER_TYPES.contains(type)) return "redirect:/manage/departments";
        m.addAttribute("type", type);
        m.addAttribute("types", RoomType.values());
        return "manage";
    }

    @GetMapping("/availability")
    public String availability(Model m) {
        CampusUser u = access.user();
        boolean all = u.has(Permission.MASTER_MANAGE);
        m.addAttribute("faculty", faculty.findAllFull().stream().filter(f -> all || f.getId().equals(u.getFacultyId()))
                .map(f -> new Option(f.getId(), f.getName())).toList());
        m.addAttribute("periods", periods.findAllByOrderByOrdinalNo());
        return "availability";
    }

    @GetMapping("/users")
    public String users(Model m) {
        m.addAttribute("roles", roles.findAll());
        m.addAttribute("departments", departments.findAll());
        m.addAttribute("faculty", faculty.findAllFull());
        m.addAttribute("sections", sections.findAllFull());
        return "users";
    }

    @GetMapping("/roles")
    public String roles(Model m) {
        Map<String, List<Permission>> groups = new LinkedHashMap<>();
        for (Permission p : Permission.values()) groups.computeIfAbsent(p.getGroup(), k -> new ArrayList<>()).add(p);
        m.addAttribute("roles", roles.findAll());
        m.addAttribute("groups", groups);
        return "roles";
    }

    @GetMapping("/audit")
    public String audit(Model m) {
        m.addAttribute("logs", auditLogs.findTop200ByOrderByIdDesc());
        m.addAttribute("fmt", DateTimeFormatter.ofPattern("d MMM, HH:mm:ss"));
        return "audit";
    }

    @GetMapping("/profile")
    public String profile(Model m) {
        m.addAttribute("me", access.user());
        return "profile";
    }
}
