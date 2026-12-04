package com.campusgrid;

import static org.junit.jupiter.api.Assertions.*;

import com.campusgrid.repo.SectionRepository;
import com.campusgrid.security.CampusUserDetailsService;
import java.net.*;
import java.net.http.*;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.*;
import java.util.regex.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Real Tomcat, real logins: renders every JSP and calls the plain servlets, which MockMvc cannot do. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"spring.profiles.active=test", "app.demo-data=true",
        "spring.datasource.url=jdbc:h2:mem:real;MODE=MySQL;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password="})
class RealServerTest {
    private static final Map<String, String> DEMO = Map.of("admin", "Admin@123", "coordinator", "Coord@123", "hod", "Hod@12345",
            "faculty", "Faculty@123", "student", "Student@123");

    @LocalServerPort int port;
    @Autowired CampusUserDetailsService users;
    @Autowired SectionRepository sections;

    private HttpResponse<String> get(HttpClient c, String path) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).header("Accept", "text/html").build(), BodyHandlers.ofString());
    }

    private HttpClient login(String user) throws Exception {
        HttpClient c = HttpClient.newBuilder().cookieHandler(new CookieManager()).followRedirects(HttpClient.Redirect.NORMAL).build();
        Matcher m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(get(c, "/login").body());
        assertTrue(m.find(), "login page has a CSRF token");
        String form = "username=" + user + "&password=" + URLEncoder.encode(DEMO.get(user), "UTF-8") + "&_csrf=" + URLEncoder.encode(m.group(1), "UTF-8");
        HttpResponse<String> r = c.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build(), BodyHandlers.ofString());
        assertTrue(r.body().contains("Hello, "), user + " reaches the dashboard");
        return c;
    }

    @Test
    void everyPageRendersForTheRolesThatMayOpenIt() throws Exception {
        for (String user : DEMO.keySet()) {
            HttpClient c = login(user);
            for (String page : List.of("/", "/timetable", "/generate", "/floorplan", "/availability", "/manage/rooms", "/manage/periods", "/users", "/roles", "/audit", "/profile")) {
                HttpResponse<String> r = get(c, page);
                assertTrue(r.statusCode() == 200 || r.statusCode() == 403 && !user.equals("admin"), user + " " + page + " -> " + r.statusCode());
                assertTrue(r.body().contains("</html>"), "complete page: " + user + " " + page + " -> " + r.statusCode());
            }
        }
    }

    @Test
    void exportServletHonoursDataScope() throws Exception {
        HttpClient c = login("faculty");
        String ok = get(c, "/servlet/export?view=faculty&id=" + users.loadUserByUsername("faculty").getFacultyId()).body();
        assertTrue(ok.startsWith("Day,Period") && ok.lines().count() == 5);
        assertEquals(403, get(c, "/servlet/export?view=section&id=" + sections.findAll().get(0).getId()).statusCode());
        assertEquals(400, get(c, "/servlet/export?view=faculty&id=abc").statusCode());
    }

    @Test
    void occupancyServletReturnsJson() throws Exception {
        HttpResponse<String> r = get(login("student"), "/servlet/occupancy?day=3&period=3");
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("courseName"));
    }
}
