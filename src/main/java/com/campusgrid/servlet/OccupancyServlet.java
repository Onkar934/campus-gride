package com.campusgrid.servlet;

import com.campusgrid.service.EntryView;
import com.campusgrid.service.TimetableService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.context.support.SpringBeanAutowiringSupport;

/**
 * Plain Jakarta Servlet polled by the floor plan: which rooms are in use in one slot.
 * GET /servlet/occupancy?day=0&period=2[&tt=5] returns {"roomId": {class}, ...}
 */
@WebServlet(name = "occupancyServlet", urlPatterns = "/servlet/occupancy")
public class OccupancyServlet extends HttpServlet {
    @Autowired
    private transient TimetableService timetables;
    @Autowired
    private transient ObjectMapper json;

    @Override
    public void init() throws ServletException {
        SpringBeanAutowiringSupport.processInjectionBasedOnServletContext(this, getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            int day = Integer.parseInt(req.getParameter("day"));
            int period = Integer.parseInt(req.getParameter("period"));
            String tt = req.getParameter("tt");
            List<EntryView> all = timetables.all(tt == null || tt.isBlank() ? null : Long.valueOf(tt));
            Map<Long, EntryView> busy = new LinkedHashMap<>();
            for (EntryView e : all) {
                if (e.day() == day && period >= e.period() && period < e.period() + e.length()) busy.put(e.roomId(), e);
            }
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Cache-Control", "no-store");
            json.writeValue(res.getWriter(), busy);
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "day and period must be numbers");
        } catch (AccessDeniedException e) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }
}
