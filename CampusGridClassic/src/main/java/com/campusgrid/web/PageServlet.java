package com.campusgrid.web;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.RoleDao;
import com.campusgrid.dao.RoleDaoImpl;
import com.campusgrid.model.Entry;
import com.campusgrid.model.Faculty;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Option;
import com.campusgrid.model.Period;
import com.campusgrid.model.Permissions;
import com.campusgrid.model.Room;
import com.campusgrid.model.RoomTypes;
import com.campusgrid.model.Section;
import com.campusgrid.model.Timetable;
import com.campusgrid.service.AuditService;
import com.campusgrid.service.FloorService;
import com.campusgrid.service.TimetableService;
import com.campusgrid.util.Clock;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Prepares what each page needs and forwards to its JSP. */
@WebServlet(urlPatterns = {"", "/timetable", "/generate", "/floorplan", "/manage/*", "/availability", "/users", "/roles", "/audit", "/profile"})
public class PageServlet extends HttpServlet {
    private static final String[] MASTER_TYPES = {"departments", "buildings", "floors", "rooms", "faculty", "sections", "courses", "offerings", "periods"};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    private final DataDao data = new DataDaoImpl();
    private final RoleDao roles = new RoleDaoImpl();
    private final TimetableService timetables = new TimetableService();
    private final FloorService floors = new FloorService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        LoginUser u = (LoginUser) req.getAttribute("me");
        req.setAttribute("days", Clock.DAYS);
        req.setAttribute("daysCsv", String.join(",", Clock.DAYS));
        String path = req.getServletPath();
        String view;
        if (path.equals("")) view = dashboard(req, u);
        else if (path.equals("/timetable")) view = timetable(req, u);
        else if (path.equals("/generate")) view = generate(req, u);
        else if (path.equals("/floorplan")) view = floorplan(req, u);
        else if (path.equals("/manage")) view = manage(req, res);
        else if (path.equals("/availability")) view = availability(req, u);
        else if (path.equals("/users")) view = users(req);
        else if (path.equals("/roles")) view = rolesPage(req);
        else if (path.equals("/audit")) view = audit(req);
        else view = "profile";
        if (view == null) return; // redirected
        req.getRequestDispatcher("/WEB-INF/jsp/" + view + ".jsp").forward(req, res);
    }

    private String dashboard(HttpServletRequest req, LoginUser u) {
        List<Period> ps = data.periods();
        Clock.Now now = Clock.now(ps);
        List<Entry> all = timetables.all(u, null);
        int rooms = 0;
        for (Room r : data.rooms()) if (r.isTeaching()) rooms++;

        int[][] used = new int[Clock.DAYS.size()][ps.size()];
        int usedTotal = 0;
        for (Entry e : all) {
            for (int p = e.getPeriod(); p < Math.min(e.getPeriod() + e.getLength(), ps.size()); p++) {
                used[e.getDay()][p]++;
                usedTotal++;
            }
        }
        int slots = Math.max(1, rooms * Clock.AUTO_DAYS * ps.size());
        List<Entry> mine = new ArrayList<Entry>();
        for (Entry e : all) {
            boolean isMine = u.getFacultyId() != null && e.getFacultyId() == u.getFacultyId().longValue()
                    || u.getSectionId() != null && e.getSectionId() == u.getSectionId().longValue();
            if (e.getDay() == now.getDay() && isMine) mine.add(e);
        }
        req.setAttribute("now", now);
        req.setAttribute("periods", ps);
        req.setAttribute("published", timetables.resolve(u, null));
        req.setAttribute("hasOwn", u.getFacultyId() != null || u.getSectionId() != null);
        req.setAttribute("mine", mine);
        req.setAttribute("used", used);
        req.setAttribute("roomCount", rooms);
        req.setAttribute("utilisation", Math.round(100.0 * usedTotal / slots));
        req.setAttribute("sectionCount", data.count("sections"));
        req.setAttribute("facultyCount", data.count("faculty"));
        req.setAttribute("courseCount", data.count("courses"));
        req.setAttribute("classCount", all.size());
        return "dashboard";
    }

    private String timetable(HttpServletRequest req, LoginUser u) {
        boolean viewAll = u.has(Permissions.TIMETABLE_VIEW_ALL);
        List<Option> sections = new ArrayList<Option>();
        for (Section s : data.sections()) {
            if (viewAll || u.getSectionId() != null && s.getId() == u.getSectionId().longValue()) {
                Option o = new Option(s.getId(), s.getName());
                o.setProgram(s.getDepartmentName());
                o.setSemester(ROMAN[s.getSemester()]);
                o.setDivision(s.getDivision());
                sections.add(o);
            }
        }
        List<Option> faculty = new ArrayList<Option>();
        for (Faculty f : data.faculty()) {
            if (viewAll || u.getFacultyId() != null && f.getId() == u.getFacultyId().longValue()) faculty.add(new Option(f.getId(), f.getName()));
        }
        List<Option> rooms = new ArrayList<Option>();
        if (viewAll) for (Room r : data.rooms()) if (r.isTeaching()) rooms.add(new Option(r.getId(), r.getCode()));
        req.setAttribute("periods", data.periods());
        req.setAttribute("timetables", timetables.visible(u));
        req.setAttribute("sections", sections);
        req.setAttribute("faculty", faculty);
        req.setAttribute("rooms", rooms);
        return "timetable";
    }

    private String generate(HttpServletRequest req, LoginUser u) {
        req.setAttribute("timetables", timetables.visible(u));
        return "generate";
    }

    private String floorplan(HttpServletRequest req, LoginUser u) {
        List<Period> ps = data.periods();
        req.setAttribute("floors", floors.floors());
        req.setAttribute("periods", ps);
        req.setAttribute("timetables", timetables.visible(u));
        req.setAttribute("now", Clock.now(ps));
        req.setAttribute("types", RoomTypes.list());
        return "floorplan";
    }

    private String manage(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String type = req.getPathInfo() == null ? "" : req.getPathInfo().substring(1);
        boolean known = false;
        for (String t : MASTER_TYPES) if (t.equals(type)) known = true;
        if (!known) {
            res.sendRedirect(req.getContextPath() + "/manage/departments");
            return null;
        }
        req.setAttribute("type", type);
        req.setAttribute("types", RoomTypes.list());
        return "manage";
    }

    private String availability(HttpServletRequest req, LoginUser u) {
        boolean all = u.has(Permissions.MASTER_MANAGE);
        List<Option> faculty = new ArrayList<Option>();
        for (Faculty f : data.faculty()) {
            if (all || u.getFacultyId() != null && f.getId() == u.getFacultyId().longValue()) faculty.add(new Option(f.getId(), f.getName()));
        }
        req.setAttribute("faculty", faculty);
        req.setAttribute("periods", data.periods());
        return "availability";
    }

    private String users(HttpServletRequest req) {
        req.setAttribute("roles", roles.findAll());
        req.setAttribute("departments", data.departments());
        req.setAttribute("faculty", data.faculty());
        req.setAttribute("sections", data.sections());
        return "users";
    }

    private String rolesPage(HttpServletRequest req) {
        req.setAttribute("roles", roles.findAll());
        req.setAttribute("groups", Permissions.groups());
        return "roles";
    }

    private String audit(HttpServletRequest req) {
        req.setAttribute("logs", AuditService.latest());
        return "audit";
    }
}
