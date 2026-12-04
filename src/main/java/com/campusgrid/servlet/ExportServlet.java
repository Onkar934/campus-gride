package com.campusgrid.servlet;

import com.campusgrid.service.Clock;
import com.campusgrid.service.EntryView;
import com.campusgrid.service.NotFoundException;
import com.campusgrid.service.TimetableService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.context.support.SpringBeanAutowiringSupport;

/** Plain Jakarta Servlet that streams a timetable as CSV. Same data-scope rules as the screen. */
@WebServlet(name = "exportServlet", urlPatterns = "/servlet/export")
public class ExportServlet extends HttpServlet {
    @Autowired
    private transient TimetableService timetables;

    @Override
    public void init() throws ServletException {
        SpringBeanAutowiringSupport.processInjectionBasedOnServletContext(this, getServletContext());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            String tt = req.getParameter("tt");
            String view = req.getParameter("view") == null ? "" : req.getParameter("view");
            var rows = timetables.view(tt == null || tt.isBlank() ? null : Long.valueOf(tt), view, Long.valueOf(req.getParameter("id")));
            res.setContentType("text/csv");
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Content-Disposition", "attachment; filename=\"timetable.csv\"");
            PrintWriter out = res.getWriter();
            out.write("Day,Period,Periods,Course,Title,Section,Batch,Faculty,Room,Location\r\n");
            for (EntryView e : rows) {
                out.write(String.join(",", Clock.DAYS.get(e.day()), "P" + (e.period() + 1), String.valueOf(e.length()), csv(e.courseCode()),
                        csv(e.courseName()), csv(e.section()), csv(e.batch() == null ? "" : e.batch()), csv(e.faculty()), csv(e.room()), csv(e.place())) + "\r\n");
            }
        } catch (NumberFormatException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, "id must be a number");
        } catch (IllegalArgumentException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (NotFoundException e) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
        } catch (AccessDeniedException e) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
    }

    /** Quotes the value, and neutralises text a spreadsheet would run as a formula. */
    private static String csv(String s) {
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return '"' + s.replace("\"", "\"\"") + '"';
    }
}
