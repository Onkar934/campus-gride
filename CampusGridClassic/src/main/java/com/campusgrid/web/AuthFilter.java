package com.campusgrid.web;

import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Permissions;
import com.campusgrid.service.AuthService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Guards every URL. It re-reads the user's role and permissions from the database on each request, so changing the
 * permission matrix or disabling an account takes effect without a new login.
 */
@WebFilter("/*")
public class AuthFilter implements Filter {
    private final AuthService auth = new AuthService();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (isPublic(path)) {
            chain.doFilter(req, res);
            return;
        }
        boolean api = path.startsWith("/api/");
        HttpSession session = req.getSession(false);
        LoginUser user = session == null ? null : (LoginUser) session.getAttribute("user");
        if (user != null) {
            LoginUser fresh = auth.load(user.getUsername());
            if (fresh == null || !fresh.isEnabled()) { // deleted or disabled: sign them out
                session.invalidate();
                user = null;
            } else {
                user = fresh;
                session.setAttribute("user", fresh);
            }
        }
        if (user == null) {
            if (api) {
                res.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                res.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }
        String[] needed = permissionsFor(path);
        if (needed != null && !hasAny(user, needed)) {
            if (api) {
                ApiServlet.fail(res, HttpServletResponse.SC_FORBIDDEN, "You do not have permission for this");
            } else {
                res.sendError(HttpServletResponse.SC_FORBIDDEN);
            }
            return;
        }
        // Forms from other sites cannot add this header, so a write must come from our own JavaScript.
        if (api && !req.getMethod().equals("GET") && !"fetch".equals(req.getHeader("X-Requested-With"))) {
            ApiServlet.fail(res, HttpServletResponse.SC_FORBIDDEN, "The request was not accepted");
            return;
        }
        req.setAttribute("me", user);
        req.setAttribute("perm", user.getPerm());
        res.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, res);
    }

    private static boolean isPublic(String path) {
        return path.equals("/login") || path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/img/") || path.equals("/favicon.ico");
    }

    private static boolean hasAny(LoginUser u, String[] permissions) {
        for (String p : permissions) if (u.has(p)) return true;
        return false;
    }

    /** The permissions of which one is enough to open this URL, or null when any signed-in user may. */
    private static String[] permissionsFor(String path) {
        if (path.equals("/timetable") || path.startsWith("/api/timetable/")) return new String[] {Permissions.TIMETABLE_VIEW_OWN, Permissions.TIMETABLE_VIEW_ALL};
        if (path.equals("/generate")) return new String[] {Permissions.TIMETABLE_GENERATE, Permissions.TIMETABLE_PUBLISH};
        if (path.equals("/floorplan") || path.startsWith("/api/floors/") || path.equals("/servlet/occupancy")) return new String[] {Permissions.FLOORPLAN_VIEW};
        if (path.equals("/servlet/export")) return new String[] {Permissions.REPORT_EXPORT};
        if (path.equals("/availability")) return new String[] {Permissions.AVAILABILITY_EDIT_OWN, Permissions.MASTER_MANAGE};
        if (path.startsWith("/manage/") || path.startsWith("/api/master/")) return new String[] {Permissions.MASTER_MANAGE};
        if (path.equals("/users") || path.startsWith("/api/users")) return new String[] {Permissions.USER_MANAGE};
        if (path.equals("/roles") || path.startsWith("/api/roles/")) return new String[] {Permissions.ROLE_MANAGE};
        if (path.equals("/audit")) return new String[] {Permissions.AUDIT_VIEW};
        return null;
    }
}
