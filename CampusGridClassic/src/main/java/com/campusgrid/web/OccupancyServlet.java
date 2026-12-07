package com.campusgrid.web;

import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.service.TimetableService;
import com.campusgrid.util.ForbiddenException;
import com.campusgrid.util.Json;
import com.campusgrid.util.NotFoundException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Polled by the floor plan: which rooms are in use in one slot.
 * GET /servlet/occupancy?day=0&period=2[&tt=5] returns {"roomId": {class}, ...}
 */
@WebServlet(name = "occupancyServlet", urlPatterns = "/servlet/occupancy")
public class OccupancyServlet extends HttpServlet {
    private final TimetableService timetables = new TimetableService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            LoginUser u = (LoginUser) req.getAttribute("me");
            int day = Integer.parseInt(req.getParameter("day"));
            int period = Integer.parseInt(req.getParameter("period"));
            String tt = req.getParameter("tt");
            Map<String, Object> busy = new LinkedHashMap<String, Object>();
            for (Entry e : timetables.all(u, tt == null || tt.trim().isEmpty() ? null : Long.valueOf(tt))) {
                if (e.getDay() == day && period >= e.getPeriod() && period < e.getPeriod() + e.getLength()) busy.put(String.valueOf(e.getRoomId()), e.toJson());
            }
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Cache-Control", "no-store");
            res.getWriter().write(Json.write(busy));
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "day and period must be numbers");
        } catch (NotFoundException e) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (ForbiddenException e) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }
}
