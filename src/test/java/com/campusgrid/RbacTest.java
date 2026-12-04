package com.campusgrid;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.CampusUser;
import com.campusgrid.security.CampusUserDetailsService;
import com.campusgrid.service.EntryView;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Starts the whole application on an in-memory database and checks who may do what. */
@SpringBootTest(properties = {"spring.profiles.active=test", "app.demo-data=true", "spring.datasource.url=jdbc:h2:mem:t;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password="})
@AutoConfigureMockMvc
class RbacTest {
    @Autowired MockMvc mvc;
    @Autowired CampusUserDetailsService users;
    @Autowired AppUserRepository userRepo;
    @Autowired RoleRepository roleRepo;
    @Autowired SectionRepository sections;
    @Autowired DepartmentRepository departments;
    @Autowired TimetableRepository timetables;
    @Autowired ScheduleEntryRepository entries;

    private int code(String user, MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.with(user(users.loadUserByUsername(user))).with(csrf())).andReturn().getResponse().getStatus();
    }

    @Test
    void sampleTimetableIsCompleteAndFreeOfClashes() {
        Timetable t = timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED).orElseThrow();
        assertEquals(t.getTotal(), t.getPlaced());
        Set<String> seen = new HashSet<>();
        for (ScheduleEntry e : entries.findFull(t.getId())) {
            EntryView v = EntryView.of(e);
            for (int p = v.period(); p < v.period() + v.length(); p++) {
                String at = "@" + v.day() + "/" + p;
                assertTrue((v.parallelGroup() != null || seen.add("s" + v.sectionId() + at)) && seen.add("f" + v.facultyId() + at) && seen.add("r" + v.roomId() + at));
            }
        }
    }

    @Test
    void aimlMatchesThePrintedSheet() {
        Timetable t = timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED).orElseThrow();
        Map<String, String> cell = new TreeMap<>();
        for (ScheduleEntry e : entries.findFull(t.getId())) {
            EntryView v = EntryView.of(e);
            if (v.section().equals("AIML-5A")) cell.merge(v.day() + "/" + v.period(), v.shortName() + " " + v.room(), (a, b) -> a.compareTo(b) < 0 ? a + " + " + b : b + " + " + a);
        }
        assertEquals("DL Lab 209 + FSD II 210", cell.get("0/2"));
        assertEquals("Mini Project 209 + Mini Project 306", cell.get("0/0"));
        assertEquals("CC 204 + EH 202", cell.get("1/4"));
        assertEquals("OE I (App. Fin) 317 + OE I (HCI) 408", cell.get("3/6"));
        assertEquals("Comm 1 202", cell.get("4/6"));
        assertEquals(26, cell.size()); // 6 + 6 + 2 + 6 + 6 filled blocks on the sheet
        assertTrue(cell.keySet().stream().noneMatch(k -> k.startsWith("2/4") || k.startsWith("2/5") || k.startsWith("5/")));
    }

    @Test
    void parallelClassesMoveTogether() throws Exception {
        Timetable t = timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED).orElseThrow();
        ScheduleEntry lab = entries.findFull(t.getId()).stream().filter(e -> "Lab 1".equals(e.getOffering().getParallelGroup())).findFirst().orElseThrow();
        assertEquals(200, code("admin", post("/api/entries/" + lab.getId() + "/move").contentType(MediaType.APPLICATION_JSON).content("{\"day\":5,\"period\":0}")));
        List<ScheduleEntry> moved = entries.findFull(t.getId()).stream().filter(e -> "Lab 1".equals(e.getOffering().getParallelGroup())).toList();
        assertEquals(2, moved.size());
        assertTrue(moved.stream().allMatch(e -> e.getDay() == 5 && e.getStartPeriod() == 0));
        assertEquals(200, code("admin", post("/api/entries/" + lab.getId() + "/move").contentType(MediaType.APPLICATION_JSON).content("{\"day\":0,\"period\":2}")));
    }

    @Test
    void pagesFollowThePermissionMatrix() throws Exception {
        Map<String, Set<String>> allowed = Map.of(
                "admin", Set.of("/", "/timetable", "/generate", "/floorplan", "/manage/rooms", "/users", "/roles", "/audit", "/availability", "/profile"),
                "coordinator", Set.of("/", "/timetable", "/generate", "/floorplan", "/manage/rooms", "/availability", "/profile"),
                "hod", Set.of("/", "/timetable", "/floorplan", "/availability", "/profile"),
                "faculty", Set.of("/", "/timetable", "/floorplan", "/availability", "/profile"),
                "student", Set.of("/", "/timetable", "/floorplan", "/profile"));
        for (String user : allowed.keySet()) {
            for (String page : allowed.get("admin")) {
                assertEquals(allowed.get(user).contains(page) ? 200 : 403, code(user, get(page)), user + " " + page);
            }
        }
    }

    @Test
    void anonymousIsSentToLoginAndApiGets401() throws Exception {
        mvc.perform(get("/timetable")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void writesNeedACsrfToken() throws Exception {
        mvc.perform(post("/api/generate").with(user(users.loadUserByUsername("admin"))).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentSeesOnlyOwnSection() throws Exception {
        Long own = users.loadUserByUsername("student").getSectionId();
        Long other = sections.findAll().stream().map(Section::getId).filter(i -> !i.equals(own)).findFirst().orElseThrow();
        assertEquals(200, code("student", get("/api/timetable/section/" + own)));
        assertEquals(403, code("student", get("/api/timetable/section/" + other)));
        assertEquals(403, code("student", get("/servlet/export?view=section&id=" + own)));
        // MockMvc only drives the DispatcherServlet, so a permitted servlet URL shows up as "not 403"
        assertNotEquals(403, code("student", get("/servlet/occupancy?day=0&period=0")));
    }

    @Test
    void hodMayMoveOnlyOwnDepartment() throws Exception {
        Long dept = users.loadUserByUsername("hod").getDepartmentId();
        Timetable t = timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED).orElseThrow();
        for (boolean own : new boolean[] {true, false}) {
            ScheduleEntry e = entries.findFull(t.getId()).stream()
                    .filter(x -> x.getOffering().getSection().getDepartment().getId().equals(dept) == own).findFirst().orElseThrow();
            assertEquals(own ? 200 : 403, code("hod", get("/api/entries/" + e.getId() + "/options")));
            assertEquals(403, code("student", get("/api/entries/" + e.getId() + "/options")));
        }
    }

    @Test
    void aClashingMoveIsRejected() throws Exception {
        Timetable t = timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED).orElseThrow();
        List<ScheduleEntry> all = entries.findFull(t.getId());
        ScheduleEntry a = all.stream().filter(x -> x.getLength() == 1).findFirst().orElseThrow();
        ScheduleEntry b = all.stream().filter(x -> x.getOffering().getSection().getId().equals(a.getOffering().getSection().getId())
                && !x.overlaps(a.getDay(), a.getStartPeriod(), 1)).findFirst().orElseThrow();
        assertEquals(400, code("admin", post("/api/entries/" + a.getId() + "/move").contentType(MediaType.APPLICATION_JSON)
                .content("{\"day\":" + b.getDay() + ",\"period\":" + b.getStartPeriod() + "}")));
    }

    @Test
    void removingAPermissionTakesEffectForAnExistingSession() throws Exception {
        var loggedIn = users.loadUserByUsername("student"); // principal captured BEFORE the change
        Role r = roleRepo.findByName("STUDENT").orElseThrow();
        Set<Permission> before = new HashSet<>(r.getPermissions());
        r.getPermissions().remove(Permission.FLOORPLAN_VIEW);
        roleRepo.save(r);
        try {
            mvc.perform(get("/floorplan").with(user(loggedIn))).andExpect(status().isForbidden());
        } finally {
            r.setPermissions(before);
            roleRepo.save(r);
        }
    }

    @Test
    void theLastAdministratorCannotBeDisabled() throws Exception {
        AppUser a = userRepo.findByUsername("admin").orElseThrow();
        assertEquals(400, code("admin", put("/api/users/" + a.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"fullName\":\"X\",\"enabled\":false,\"role\":" + a.getRole().getId() + "}")));
    }

    @Test
    void teachersSignInWithTheirTimetableName() throws Exception {
        for (String typed : List.of("stuti.ahuja", "Stuti Ahuja", "  Prof. Stuti   Ahuja ")) {
            mvc.perform(post("/login").param("username", typed).param("password", "Faculty@123").with(csrf()))
                    .andExpect(redirectedUrl("/"));
        }
        mvc.perform(post("/login").param("username", "Stuti Ahuja").param("password", "wrong").with(csrf()))
                .andExpect(redirectedUrl("/login?error"));
        CampusUser u = users.loadUserByUsername("Shivangi Mehta");
        assertEquals("Shivangi Mehta", u.getFullName());
        assertEquals("FACULTY", userRepo.findByUsername("shivangi.mehta").orElseThrow().getRole().getName());
    }

    @Test
    void recordsInUseCannotBeDeleted() throws Exception {
        assertEquals(409, code("admin", delete("/api/master/departments/" + departments.findAll().get(0).getId())));
    }
}
