package com.campusgrid.web;

import com.campusgrid.dao.RoleDao;
import com.campusgrid.dao.RoleDaoImpl;
import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Permissions;
import com.campusgrid.model.Room;
import com.campusgrid.model.RoomTypes;
import com.campusgrid.model.User;
import com.campusgrid.service.Access;
import com.campusgrid.service.AvailabilityService;
import com.campusgrid.service.FloorService;
import com.campusgrid.service.GeneratorService;
import com.campusgrid.service.MasterService;
import com.campusgrid.service.TimetableService;
import com.campusgrid.service.UserService;
import com.campusgrid.util.ConflictException;
import com.campusgrid.util.ForbiddenException;
import com.campusgrid.util.Json;
import com.campusgrid.util.NotFoundException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The data the JavaScript asks for, as JSON. Reads are GET; writes are POST with a "_method" field
 * (PUT or DELETE) because a form body is only read on POST. Every failure becomes {"error": "message"}.
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private final TimetableService timetables = new TimetableService();
    private final GeneratorService generator = new GeneratorService();
    private final FloorService floors = new FloorService();
    private final MasterService master = new MasterService();
    private final UserService users = new UserService();
    private final AvailabilityService availability = new AvailabilityService();
    private final RoleDao roles = new RoleDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        handle("GET", req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String override = req.getParameter("_method");
        handle(override == null ? "POST" : override.toUpperCase(), req, res);
    }

    private void handle(String method, HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            LoginUser u = (LoginUser) req.getAttribute("me");
            String info = req.getPathInfo() == null ? "" : req.getPathInfo();
            String[] seg = info.length() > 1 ? info.substring(1).split("/") : new String[0];
            Object result = route(method, seg, req, u);
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Cache-Control", "no-store");
            if (result != null) res.getWriter().write(Json.write(result));
        } catch (NumberFormatException e) {
            fail(res, 400, "The request could not be read");
        } catch (IllegalArgumentException e) {
            fail(res, 400, e.getMessage());
        } catch (NotFoundException e) {
            fail(res, 404, e.getMessage());
        } catch (ForbiddenException e) {
            fail(res, 403, e.getMessage());
        } catch (ConflictException e) {
            fail(res, 409, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            fail(res, 500, "Something went wrong. Try again.");
        }
    }

    private Object route(String m, String[] s, HttpServletRequest req, LoginUser u) {
        int n = s.length;
        String top = n > 0 ? s[0] : "";

        // ------------------------------------------------------------------ timetable
        if (top.equals("timetable") && n == 3 && m.equals("GET")) {
            return Json.list(timetables.view(u, optionalId(req, "tt"), s[1], Long.parseLong(s[2])));
        }
        if (top.equals("entries") && n == 3 && s[2].equals("options") && m.equals("GET")) {
            Access.require(u, Permissions.TIMETABLE_EDIT);
            return Json.list(timetables.options(u, Long.parseLong(s[1])));
        }
        if (top.equals("entries") && n == 3 && s[2].equals("move") && m.equals("POST")) {
            Access.require(u, Permissions.TIMETABLE_EDIT);
            Entry moved = timetables.move(u, Long.parseLong(s[1]), Integer.parseInt(req.getParameter("day")),
                    Integer.parseInt(req.getParameter("period")), optionalId(req, "roomId"));
            return moved.toJson();
        }
        if (top.equals("generate") && n == 1 && m.equals("POST")) {
            Access.require(u, Permissions.TIMETABLE_GENERATE);
            String name = req.getParameter("name");
            if (name == null || name.trim().isEmpty() || name.length() > 80) throw new IllegalArgumentException("Give the draft a name (80 characters at most)");
            return generator.generate(name.trim(), u.getUsername()).toJson();
        }
        if (top.equals("drafts") && n == 3 && s[2].equals("publish") && m.equals("POST")) {
            Access.require(u, Permissions.TIMETABLE_PUBLISH);
            timetables.publish(u, Long.parseLong(s[1]));
            return null;
        }
        if (top.equals("drafts") && n == 2 && m.equals("DELETE")) {
            Access.require(u, Permissions.TIMETABLE_GENERATE);
            timetables.delete(u, Long.parseLong(s[1]));
            return null;
        }

        // ------------------------------------------------------------------ floor plan
        if (top.equals("floors")) {
            if (n == 2 && s[1].equals("free") && m.equals("GET")) {
                String type = req.getParameter("type");
                if (type != null && type.isEmpty()) type = null;
                if (type != null && !RoomTypes.exists(type)) throw new IllegalArgumentException("Unknown room type");
                String cap = req.getParameter("capacity");
                List<Room> free = floors.free(u, optionalId(req, "tt"), Integer.parseInt(req.getParameter("day")), Integer.parseInt(req.getParameter("period")),
                        cap == null || cap.isEmpty() ? 0 : Integer.parseInt(cap), type);
                return Json.list(free);
            }
            if (n == 3 && s[1].equals("rooms") && s[2].matches("\\d+") && m.equals("DELETE")) {
                Access.require(u, Permissions.FLOORPLAN_EDIT);
                floors.deleteRoom(u, Long.parseLong(s[2]));
                return null;
            }
            if (n == 4 && s[1].equals("rooms") && s[3].equals("schedule") && m.equals("GET")) {
                return Json.list(floors.roomSchedule(u, optionalId(req, "tt"), Long.parseLong(s[2])));
            }
            if (n == 3 && s[2].equals("rooms") && m.equals("GET")) {
                return Json.list(floors.rooms(Long.parseLong(s[1])));
            }
            if (n == 3 && s[2].equals("rooms") && m.equals("POST")) {
                Access.require(u, Permissions.FLOORPLAN_EDIT);
                String cap = req.getParameter("capacity");
                return floors.addRoom(u, Long.parseLong(s[1]), req.getParameter("code"), req.getParameter("name"), req.getParameter("type"),
                        cap == null || cap.isEmpty() ? 0 : Integer.parseInt(cap)).toJson();
            }
            if (n == 3 && s[2].equals("layout") && m.equals("PUT")) {
                Access.require(u, Permissions.FLOORPLAN_EDIT);
                List<long[]> boxes = new ArrayList<long[]>();
                String[] raw = req.getParameterValues("box");
                if (raw != null) {
                    for (String b : raw) { // "roomId:x:y:w:h"
                        String[] p = b.split(":");
                        if (p.length != 5) throw new IllegalArgumentException("The request could not be read");
                        boxes.add(new long[] {Long.parseLong(p[0]), Math.round(Double.parseDouble(p[1])), Math.round(Double.parseDouble(p[2])),
                                Math.round(Double.parseDouble(p[3])), Math.round(Double.parseDouble(p[4]))});
                    }
                }
                floors.saveLayout(u, Long.parseLong(s[1]), boxes);
                return null;
            }
        }

        // ------------------------------------------------------------------ availability
        if (top.equals("availability") && n == 2) {
            if (m.equals("GET")) return availability.get(u, Long.parseLong(s[1]));
            if (m.equals("PUT")) {
                String[] slots = req.getParameterValues("slot");
                availability.set(u, Long.parseLong(s[1]), slots == null ? new String[0] : slots);
                return null;
            }
        }

        // ------------------------------------------------------------------ academic data
        if (top.equals("master") && n >= 2) {
            Access.require(u, Permissions.MASTER_MANAGE);
            if (n == 2 && m.equals("GET")) return master.list(s[1]);
            if (n == 2 && m.equals("POST")) {
                master.save(u, s[1], null, formValues(req));
                return null;
            }
            if (n == 3 && m.equals("PUT")) {
                master.save(u, s[1], Long.valueOf(s[2]), formValues(req));
                return null;
            }
            if (n == 3 && m.equals("DELETE")) {
                master.delete(u, s[1], Long.parseLong(s[2]));
                return null;
            }
        }

        // ------------------------------------------------------------------ users and roles
        if (top.equals("users")) {
            Access.require(u, Permissions.USER_MANAGE);
            if (n == 1 && m.equals("GET")) {
                List<User> list = users.list();
                return Json.list(list);
            }
            if (n == 1 && m.equals("POST")) {
                users.save(u, null, userForm(req));
                return null;
            }
            if (n == 2 && m.equals("PUT")) {
                users.save(u, Long.valueOf(s[1]), userForm(req));
                return null;
            }
        }
        if (top.equals("roles") && n == 2 && m.equals("PUT")) {
            Access.require(u, Permissions.ROLE_MANAGE);
            String[] perms = req.getParameterValues("perm");
            users.setPermissions(u, Long.parseLong(s[1]), perms == null ? new ArrayList<String>() : new ArrayList<String>(Arrays.asList(perms)));
            return null;
        }
        if (top.equals("profile") && n == 2 && s[1].equals("password") && m.equals("POST")) {
            String current = req.getParameter("current");
            users.changeOwnPassword(u, current == null ? "" : current, req.getParameter("next"));
            return null;
        }
        throw new NotFoundException("Page");
    }

    /** Every form field except the "_method" switch. */
    private static Map<String, String> formValues(HttpServletRequest req) {
        Map<String, String> in = new LinkedHashMap<String, String>();
        Enumeration<String> names = req.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (!name.equals("_method")) in.put(name, req.getParameter(name));
        }
        return in;
    }

    private static UserService.UserForm userForm(HttpServletRequest req) {
        UserService.UserForm f = new UserService.UserForm();
        f.username = req.getParameter("username");
        f.fullName = req.getParameter("fullName");
        f.password = req.getParameter("password");
        f.enabled = "true".equals(req.getParameter("enabled"));
        f.role = optionalId(req, "role");
        f.department = optionalId(req, "department");
        f.faculty = optionalId(req, "faculty");
        f.section = optionalId(req, "section");
        return f;
    }

    private static Long optionalId(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null || v.trim().isEmpty() ? null : Long.valueOf(v.trim());
    }

    /** Sends {"error": message} with the status code. */
    public static void fail(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(Json.write(Json.map("error", message)));
    }
}
