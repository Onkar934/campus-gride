# CampusGrid

University timetable generator with an interactive floor plan and role based access control (RBAC).

## Course requirements

| Requirement | Where it is in the project |
|---|---|
| Servlets | `servlet/OccupancyServlet`, `servlet/ExportServlet` (`@WebServlet`), `security/AuthorityRefreshFilter` (servlet filter) |
| JSP | `src/main/webapp/WEB-INF/jsp` (JSTL, Spring Security tags, custom tag files in `WEB-INF/tags`) |
| Spring / Spring MVC | `web/PageController` (views), `web/ApiController` (JSON), Spring Security, Spring Boot 3.5 |
| JPA | `model` (15 entities), `repo` (Spring Data JPA repositories, JPQL, pessimistic locking) |
| Database | MySQL 8 |
| GitHub | this repository |
| Frontend | JSP and JavaScript (`src/main/resources/static`) |

## Features

- **Generator**: places every class with no section, teacher or room clash; respects room type, capacity, teacher availability, daily limits and breaks; then reduces gaps and uneven days.
- **Parallel classes**: batches (B1, B2) and electives share a slot with their own teacher and room, and move together.
- **Timetable**: college-sheet layout with faculty names; view by section, faculty or room; drag and drop with live conflict checks; print; CSV export.
- **Floor plan**: buildings and floors, live occupancy for any day and period, room schedule, free-room finder, and a drag/resize layout editor.
- **RBAC**: five roles, thirteen permissions stored in the database, an editable permission matrix that applies immediately, data scope (a student sees only their section, a HOD edits only their department), and an audit log.
- **Versions**: drafts stay private; publishing one archives the previous one.

## Run

Needs JDK 17 or newer and Maven 3.9. `run.ps1` also finds the copies bundled with IntelliJ IDEA.

With MySQL (creates the `campusgrid_v2` database, and asks for your MySQL password):

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1
```

Without any database server (H2 file in `data/`, useful as a backup during the presentation):

```powershell
powershell -ExecutionPolicy Bypass -File .\run.ps1 -Demo
```

Then open http://localhost:8080. The first start loads a sample university and generates its timetable.

Any system: set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, then `mvn package` and `java -jar target/campusgrid.war`.
To avoid setting the password each time (for example when running from IntelliJ with Smart Tomcat), create
`src/main/resources/local.yml` containing `DB_PASSWORD: your-mysql-password`. That file is ignored by Git.
The WAR also deploys to an external Tomcat 10.1.

If Maven reports `PKIX path building failed`, antivirus HTTPS scanning is replacing certificates. Set
`MAVEN_OPTS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` (`run.ps1` does this). In IntelliJ put the same option in
Settings > Build Tools > Maven > Importing > VM options and Runner > VM options.

## Demo accounts

| Role | Username | Password | Can do |
|---|---|---|---|
| Administrator | admin | Admin@123 | everything |
| Timetable Coordinator | coordinator | Coord@123 | generate, edit, publish, floor layout, academic data |
| Head of Department | hod | Hod@12345 | view all, move classes of own department |
| Faculty | faculty | Faculty@123 | own timetable, export, own availability, floor plan |
| Student | student | Student@123 | own section, floor plan |

Every AIML teacher on the timetable also has a Faculty login: type their name as shown in the timetable
(for example `Stuti Ahuja`, or `stuti.ahuja`) with password `Faculty@123`. Each sees only their own timetable.

For a real deployment set `DEMO_DATA=false` and `ADMIN_PASSWORD` before the first start: no sample data or demo accounts are created.

## How the generator works

`scheduler/TimetableSolver` is plain Java, separate from Spring.

1. **Construction**: the hardest class (fewest legal slots) goes first. If nothing is free, the cheapest occupied slot is taken and the classes in the way are evicted and placed again. Classes evicted often become more expensive to evict, which stops loops.
2. **Improvement**: simulated annealing tries 60,000 single moves. Hard rules are never broken; worse moves are accepted less and less often, so it can escape local optima.

It runs three times and keeps the best result. Manual moves are checked against the same hard rules (`TimetableService.check`).

## Architecture

```
Browser (JSP + JavaScript)
   |
Servlet filters: Spring Security, AuthorityRefreshFilter
   |
   +-- DispatcherServlet -> PageController (JSP) / ApiController (JSON)
   +-- OccupancyServlet, ExportServlet
   |
Services (rules, data scope, transactions) -> TimetableSolver
   |
Spring Data JPA / Hibernate -> MySQL
```

## Tests

`mvn test` runs 21 tests: solver hard rules, the permission matrix, data scope, CSRF, and every JSP and servlet on a real Tomcat.
