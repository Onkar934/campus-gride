# CampusGrid (classic Servlet / JSP / JDBC version)

University timetable generator with an interactive floor plan and role based access control (RBAC).
Same features as the Spring Boot version, written only with what was taught in class:
Servlets, JSP + JSTL, JDBC with the DAO pattern, a servlet Filter, HttpSession, Maven WAR and MySQL.

## Where each class topic is used

| Topic | Where |
|---|---|
| Servlets (`@WebServlet`, `doGet`, `doPost`) | `web/LoginServlet`, `LogoutServlet`, `PageServlet` (every page), `ApiServlet` (JSON for the JavaScript), `OccupancyServlet`, `ExportServlet` (CSV) |
| Servlet Filter (`@WebFilter`) | `web/AuthFilter`: login check, permission check on every URL |
| HttpSession | `LoginServlet` (new session on sign-in), `LogoutServlet` (invalidate), 30 minute timeout in `web.xml` |
| RequestDispatcher / forward | `PageServlet`, `LoginServlet` forward to the JSPs in `WEB-INF/jsp` |
| JSP, EL, JSTL (`c:if`, `c:choose`, `c:forEach`, `c:out`) | `src/main/webapp/WEB-INF/jsp`, tag files in `WEB-INF/tags` |
| JDBC (`PreparedStatement`, `ResultSet`, try-with-resources) | `dao/*Impl` |
| DAO pattern (interface + implementation) | `dao/UserDao`, `RoleDao`, `AuditDao`, `DataDao`, `MasterDao`, `TimetableDao` |
| POJO models | `model/*` |
| Connection helper | `util/DBConnection` (details in `db.properties`) |
| Servlet lifecycle / listener | `web/AppListener` creates the tables and the sample data on first start |
| MySQL | database `campusgrid_classic`, created automatically |
| JavaScript front end | `src/main/webapp/js` |

No Spring, no JPA, no Lombok, no JSON library.

## Run

1. Install MySQL and Tomcat 10.1 or newer (Tomcat 11 works). Needs JDK 17 or newer.
2. Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties` and put your MySQL password in it
   (this file is ignored by Git). Or set the environment variable `DB_PASSWORD`.
3. In IntelliJ: File > Open this folder, let Maven import, then run the `CampusGridClassic Tomcat` configuration (Smart Tomcat),
   context path `/campusgrid`. Or `mvn package` and copy `target/CampusGridClassic.war` into Tomcat's `webapps`.
4. Open http://localhost:8080/campusgrid

The first start creates the tables, loads a sample university (including the B.Tech AIML Sem V timetable with its faculty)
and generates and publishes the sample timetable. To start again from nothing, drop the database `campusgrid_classic`.

## Demo accounts

| Role | Username | Password |
|---|---|---|
| Administrator | admin | Admin@123 |
| Timetable Coordinator | coordinator | Coord@123 |
| Head of Department | hod | Hod@12345 |
| Faculty | faculty | Faculty@123 |
| Student | student | Student@123 |

Every AIML teacher also signs in with their name as printed in the timetable (for example `Stuti Ahuja`), password `Faculty@123`.
Five wrong passwords lock a name for five minutes.

## How the generator works

`solver/TimetableSolver` is plain Java and knows nothing about the database.

1. Construction: the hardest class (fewest legal slots) goes first; when nothing is free it evicts the classes in the way and places them again.
2. Improvement: simulated annealing tries 60,000 small moves to remove gaps and balance the days. Hard rules are never broken.

It runs three times and keeps the best result. Manual moves are checked against the same hard rules (`TimetableService.check`).

## Security notes

- Passwords are stored as salted SHA-256 (`util/Passwords`).
- Every request goes through `AuthFilter`, which reloads the user's role and permissions from the database, so a changed
  permission or a disabled account applies at once, even to people already signed in.
- Data scope: a student sees only their section, a teacher only their own timetable, a HOD moves only classes of their department.
- Writes through `/api` need the `X-Requested-With: fetch` header that only our own JavaScript sends.
