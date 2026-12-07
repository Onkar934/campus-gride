package com.campusgrid.web;

import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.service.TimetableService;
import com.campusgrid.util.Clock;
import com.campusgrid.util.ForbiddenException;
import com.campusgrid.util.NotFoundException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/** Streams a timetable as CSV. Same data-scope rules as the screen. */
@WebServlet(name = "exportServlet", urlPatterns = "/servlet/export")
public class ExportServlet extends HttpServlet {
    private final TimetableService timetables = new TimetableService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            LoginUser u = (LoginUser) req.getAttribute("me");
            String tt = req.getParameter("tt");
            String view = req.getParameter("view") == null ? "" : req.getParameter("view");
            List<Entry> rows = timetables.view(u, tt == null || tt.trim().isEmpty() ? null : Long.valueOf(tt), view, Long.parseLong(req.getParameter("id")));
            res.setContentType("text/csv");
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Content-Disposition", "attachment; filename=\"timetable.csv\"");
            PrintWriter out = res.getWriter();
            out.write("Day,Period,Periods,Course,Title,Section,Batch,Faculty,Room,Location\r\n");
            for (Entry e : rows) {
                out.write(Clock.DAYS.get(e.getDay()) + "," + "P" + (e.getPeriod() + 1) + "," + e.getLength() + "," + csv(e.getCourseCode()) + ","
                        + csv(e.getCourseName()) + "," + csv(e.getSection()) + "," + csv(e.getBatch() == null ? "" : e.getBatch()) + ","
                        + csv(e.getFaculty()) + "," + csv(e.getRoom()) + "," + csv(e.getPlace()) + "\r\n");
            }
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "id must be a number");
        } catch (IllegalArgumentException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (NotFoundException e) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (ForbiddenException e) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    /** Quotes the value, and neutralises text a spreadsheet would run as a formula. */
    private static String csv(String s) {
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return '"' + s.replace("\"", "\"\"") + '"';
    }
}
