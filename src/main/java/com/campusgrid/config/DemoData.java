package com.campusgrid.config;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.CampusUserDetailsService;
import com.campusgrid.service.GeneratorService;
import com.campusgrid.service.TimetableService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * First start on an empty database: creates the roles, then either the sample university with demo accounts, or
 * (DEMO_DATA=false) a single administrator whose password comes from ADMIN_PASSWORD.
 */
@Component
@RequiredArgsConstructor
public class DemoData implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoData.class);

    private final RoleRepository roles;
    private final AppUserRepository users;
    private final DepartmentRepository departments;
    private final BuildingRepository buildings;
    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final FacultyRepository faculty;
    private final UnavailabilityRepository unavailability;
    private final SectionRepository sections;
    private final CourseRepository courses;
    private final OfferingRepository offerings;
    private final PeriodRepository periods;
    private final GeneratorService generator;
    private final TimetableService timetables;
    private final PasswordEncoder encoder;
    private final TransactionTemplate tx;
    private final Environment env;

    @Value("${app.demo-data}")
    private boolean demo;
    /** Slots of the AIML sheet, kept exactly as printed when the sample timetable is built. */
    private final Map<Long, List<GeneratorService.Pin>> pins = new HashMap<>();

    @Override
    public void run(String... args) {
        if (roles.count() > 0) return;
        tx.executeWithoutResult(s -> {
            seedRoles();
            seedPeriods();
            if (demo) seedUniversity();
            else seedAdminOnly();
        });
        if (demo) {
            var report = generator.generate("Odd Semester 2026", "system", pins);
            if (report.placed() == report.total()) timetables.publish(report.timetableId());
            log.info("Sample timetable: {}/{} classes placed, quality {}", report.placed(), report.total(), report.quality());
        }
    }

    // ------------------------------------------------------------------ roles

    private void seedRoles() {
        role("ADMIN", "Administrator", "#E5386D", EnumSet.allOf(Permission.class));
        role("COORDINATOR", "Timetable Coordinator", "#6C4DF6", EnumSet.of(Permission.TIMETABLE_VIEW_ALL, Permission.TIMETABLE_GENERATE,
                Permission.TIMETABLE_EDIT, Permission.TIMETABLE_PUBLISH, Permission.REPORT_EXPORT, Permission.FLOORPLAN_VIEW,
                Permission.FLOORPLAN_EDIT, Permission.MASTER_MANAGE));
        role("HOD", "Head of Department", "#0A7FD9", EnumSet.of(Permission.TIMETABLE_VIEW_ALL, Permission.TIMETABLE_VIEW_OWN,
                Permission.TIMETABLE_EDIT, Permission.REPORT_EXPORT, Permission.FLOORPLAN_VIEW, Permission.AVAILABILITY_EDIT_OWN));
        role("FACULTY", "Faculty", "#0B8F6A", EnumSet.of(Permission.TIMETABLE_VIEW_OWN, Permission.REPORT_EXPORT,
                Permission.FLOORPLAN_VIEW, Permission.AVAILABILITY_EDIT_OWN));
        role("STUDENT", "Student", "#C26A00", EnumSet.of(Permission.TIMETABLE_VIEW_OWN, Permission.FLOORPLAN_VIEW));
    }

    private void role(String name, String label, String color, Set<Permission> p) {
        Role r = new Role();
        r.setName(name);
        r.setLabel(label);
        r.setColor(color);
        r.setPermissions(new HashSet<>(p));
        roles.save(r);
    }

    private void seedAdminOnly() {
        String password = env.getProperty("ADMIN_PASSWORD", "");
        if (password.length() < 8) throw new IllegalStateException("Set ADMIN_PASSWORD (8+ characters) to create the first administrator");
        user("admin", password, "Administrator", "ADMIN", null, null, null);
    }

    private void user(String username, String password, String fullName, String role, Department d, Faculty f, Section s) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(fullName);
        u.setRole(roles.findByName(role).orElseThrow());
        u.setDepartment(d);
        u.setFaculty(f);
        u.setSection(s);
        users.save(u);
    }

    private void seedPeriods() {
        String[][] p = {{"09:00", "10:00", null}, {"10:00", "11:00", "Tea Break"}, {"11:15", "12:15", null}, {"12:15", "13:15", "Lunch"},
                {"14:00", "15:00", null}, {"15:00", "16:00", null}, {"16:00", "17:00", null}, {"17:00", "18:00", null}};
        for (int i = 0; i < p.length; i++) {
            Period x = new Period();
            x.setOrdinalNo(i);
            x.setLabel("P" + (i + 1));
            x.setStartTime(p[i][0]);
            x.setEndTime(p[i][1]);
            x.setBreakAfter(p[i][2]);
            periods.save(x);
        }
    }

    // ------------------------------------------------------------------ sample university

    private void seedUniversity() {
        Department cse = dept("CSE", "B.Tech CSE", "#6C4DF6");
        Department ece = dept("ECE", "B.Tech ECE", "#0A7FD9");
        Department mec = dept("MEC", "B.Tech Mechanical", "#C26A00");
        Department mba = dept("MBA", "MBA", "#E5386D");

        seedBuildings();
        Section aiml = seedAiml();

        Faculty anita = fac("CS01", "Dr. Anita Deshmukh", cse);
        Faculty rahul = fac("CS02", "Prof. Rahul Kulkarni", cse);
        Faculty sneha = fac("CS03", "Prof. Sneha Iyer", cse);
        Faculty vikram = fac("CS04", "Dr. Vikram Nair", cse);
        Faculty meera = fac("CS05", "Prof. Meera Joshi", cse);
        Faculty arjun = fac("CS06", "Prof. Arjun Rao", cse);
        Faculty kavita = fac("EC01", "Dr. Kavita Menon", ece);
        Faculty sanjay = fac("EC02", "Prof. Sanjay Patil", ece);
        Faculty pooja = fac("EC03", "Prof. Pooja Reddy", ece);
        Faculty nikhil = fac("EC04", "Prof. Nikhil Shah", ece);
        Faculty ramesh = fac("ME01", "Dr. Ramesh Gupta", mec);
        Faculty divya = fac("ME02", "Prof. Divya Pillai", mec);
        Faculty imran = fac("ME03", "Prof. Imran Sheikh", mec);
        Faculty leela = fac("MB01", "Dr. Leela Krishnan", mba);
        Faculty farhan = fac("MB02", "Prof. Farhan Ali", mba);

        Section cse3a = sec("CSE-3A", cse, 3, 60);
        Section cse3b = sec("CSE-3B", cse, 3, 58);
        Section cse5a = sec("CSE-5A", cse, 5, 55);
        Section ece3a = sec("ECE-3A", ece, 3, 60);
        Section ece5a = sec("ECE-5A", ece, 5, 48);
        Section mec3a = sec("MEC-3A", mec, 3, 50);
        Section mba1a = sec("MBA-1A", mba, 1, 45);

        List<Section> s3 = List.of(cse3a, cse3b), s5 = List.of(cse5a), e3 = List.of(ece3a), e5 = List.of(ece5a), m3 = List.of(mec3a), b1 = List.of(mba1a);
        theory("CS301", "Data Structures", cse, 4, anita, s3);
        theory("CS302", "Database Systems", cse, 3, rahul, s3);
        theory("CS303", "Discrete Mathematics", cse, 3, sneha, s3);
        theory("CS304", "Java Programming", cse, 3, vikram, s3);
        theory("CS305", "Digital Logic", cse, 3, meera, s3);
        lab("CS351", "Data Structures Lab", cse, RoomType.COMPUTER_LAB, anita, s3);
        lab("CS352", "Database Lab", cse, RoomType.COMPUTER_LAB, rahul, s3);
        theory("CS501", "Operating Systems", cse, 4, arjun, s5);
        theory("CS502", "Computer Networks", cse, 3, meera, s5);
        theory("CS503", "Enterprise Java", cse, 3, vikram, s5);
        theory("CS504", "Machine Learning", cse, 3, sneha, s5);
        theory("CS505", "Software Engineering", cse, 3, arjun, s5);
        lab("CS551", "Enterprise Java Lab", cse, RoomType.COMPUTER_LAB, vikram, s5);
        lab("CS552", "Networks Lab", cse, RoomType.COMPUTER_LAB, meera, s5);

        theory("EC301", "Signals and Systems", ece, 4, kavita, e3);
        theory("EC302", "Analog Electronics", ece, 3, sanjay, e3);
        theory("EC303", "Network Theory", ece, 3, pooja, e3);
        theory("EC304", "Digital Electronics", ece, 3, nikhil, e3);
        theory("EC305", "Electromagnetics", ece, 3, kavita, e3);
        lab("EC351", "Analog Lab", ece, RoomType.ELECTRONICS_LAB, sanjay, e3);
        lab("EC352", "Digital Lab", ece, RoomType.ELECTRONICS_LAB, nikhil, e3);
        theory("EC501", "Digital Communication", ece, 4, pooja, e5);
        theory("EC502", "VLSI Design", ece, 3, nikhil, e5);
        theory("EC503", "Microcontrollers", ece, 3, sanjay, e5);
        theory("EC504", "Control Systems", ece, 3, kavita, e5);
        lab("EC551", "VLSI Lab", ece, RoomType.ELECTRONICS_LAB, nikhil, e5);
        lab("EC552", "Microcontroller Lab", ece, RoomType.ELECTRONICS_LAB, sanjay, e5);

        theory("ME301", "Thermodynamics", mec, 4, ramesh, m3);
        theory("ME302", "Fluid Mechanics", mec, 3, divya, m3);
        theory("ME303", "Manufacturing Process", mec, 3, imran, m3);
        theory("ME304", "Material Science", mec, 3, ramesh, m3);
        theory("ME305", "Kinematics", mec, 3, divya, m3);
        lab("ME351", "Fluid Mechanics Lab", mec, RoomType.MECHANICAL_LAB, divya, m3);
        lab("ME352", "Workshop", mec, RoomType.MECHANICAL_LAB, imran, m3);

        theory("MB101", "Principles of Management", mba, 4, leela, b1);
        theory("MB102", "Financial Accounting", mba, 3, farhan, b1);
        theory("MB103", "Marketing", mba, 3, leela, b1);
        theory("MB104", "Managerial Economics", mba, 3, farhan, b1);
        lab("MB151", "Business Analytics Lab", mba, RoomType.COMPUTER_LAB, farhan, b1);

        for (int[] slot : new int[][] {{0, 0}, {0, 1}, {4, 5}, {4, 6}}) block(anita, slot[0], slot[1]);
        for (int p = 4; p < 7; p++) block(kavita, 2, p);
        block(leela, 1, 0);

        user("admin", "Admin@123", "Priya Sharma", "ADMIN", null, null, null);
        user("coordinator", "Coord@123", "Suresh Pawar", "COORDINATOR", null, null, null);
        user("hod", "Hod@12345", "Dr. Neha Kapoor", "HOD", aiml.getDepartment(), facultyNamed("AI01"), null);
        user("faculty", "Faculty@123", "Bhavika Patil", "FACULTY", null, facultyNamed("AI04"), null);
        user("student", "Student@123", "Aarav Mehta", "STUDENT", null, null, aiml);
        // Every AIML teacher on the sheet can sign in with their own name (except the HOD, who has the hod account)
        for (Faculty f : faculty.findAll()) {
            if (f.getCode().startsWith("AI") && !f.getCode().equals("AI01")) {
                user(CampusUserDetailsService.loginName(f.getName()), "Faculty@123", f.getName(), "FACULTY", null, f, null);
            }
        }
    }

    private static final String[] COLORS = {"#e6deff", "#ffd9e4", "#d9e9ff", "#d3f5e6", "#ffe9c2", "#d5f3f7", "#fbdcf8", "#e7f4c8", "#ffdfd1", "#dfe1fb"};
    private static final int MON = 0, TUE = 1, WED = 2, THU = 3, FRI = 4;

    private Faculty facultyNamed(String code) {
        return faculty.findAll().stream().filter(f -> f.getCode().equals(code)).findFirst().orElseThrow();
    }

    /**
     * B.Tech AIML, Sem V, exactly as on the printed sheet, with the faculty names it gives. Where the sheet names no
     * teacher (DL, DL(OH), OE I (HCI), the second room of Mini Project and of the EH/CC pair) a sample name is used,
     * because one teacher cannot be in two rooms at once. Change those under Academic data.
     */
    private Section seedAiml() {
        Department d = dept("AIML", "B.Tech AIML", "#0B8F6A");
        seedMainBuilding();
        Section a = sec("AIML-5A", d, 5, 60);

        Faculty dl = fac("AI01", "Dr. Neha Kapoor", d);
        Faculty fsd = fac("AI02", "Anand Shimpi", d);
        Faculty sip = fac("AI03", "Stuti Ahuja", d);
        Faculty ic = fac("AI04", "Bhavika Patil", d);
        Faculty eh = fac("AI05", "Mahesh Patil", d);
        Faculty cc = fac("AI06", "Prof. Manish Tiwari", d);
        Faculty com = fac("AI07", "Rohit Sharma", d);
        Faculty fin = fac("AI08", "Kunal Saha", d);
        Faculty hci = fac("AI09", "Prof. Tanvi Sawant", d);
        Faculty guide2 = fac("AI10", "Prof. Yash Chavan", d);
        Faculty dlLab = fac("AI11", "Shivangi Mehta", d);
        Faculty guide = fac("AI12", "Pavan Kumar", d);

        RoomType lecture = RoomType.LECTURE, lab = RoomType.COMPUTER_LAB;
        offer(aiCourse("MP1", "Mini Project", "Mini Project", d, 1, 2, lab, "#a9d08e"), a, guide, "B1", "Mini Project", at(MON, 0, "209"));
        offer(aiCourse("MP1", null, null, d, 1, 2, lab, null), a, guide2, "B2", "Mini Project", at(MON, 0, "306"));
        offer(aiCourse("MP2", "Mini Project Review", "Mini Project", d, 1, 2, lab, "#a9d08e"), a, guide, null, null, at(FRI, 2, "309"));

        offer(aiCourse("DLL", "Deep Learning Lab", "DL Lab", d, 1, 2, lab, "#8497b0"), a, dlLab, "B1", "Lab 1", at(MON, 2, "209"));
        offer(aiCourse("FSD", "Full Stack Development II", "FSD II", d, 1, 2, lab, "#8497b0"), a, fsd, "B2", "Lab 1", at(MON, 2, "210"));
        offer(aiCourse("FSD", null, null, d, 1, 2, lab, null), a, fsd, "B1", "Lab 2", at(TUE, 2, "210"));
        offer(aiCourse("DLL", null, null, d, 1, 2, lab, null), a, dlLab, "B2", "Lab 2", at(TUE, 2, "209"));
        offer(aiCourse("SIPL", "SIP Lab", "SIP Lab", d, 1, 2, lab, "#bf8f00"), a, sip, "B1", "Lab 3", at(WED, 0, "101"));
        offer(aiCourse("FSDL", "Full Stack Development II Lab", "FSD II Lab", d, 1, 2, lab, "#bf8f00"), a, fsd, "B2", "Lab 3", at(WED, 0, "210"));
        offer(aiCourse("SIPL", null, null, d, 1, 2, lab, null), a, sip, "B2", "Lab 4", at(WED, 2, "102"));
        offer(aiCourse("FSDL", null, null, d, 1, 2, lab, null), a, fsd, "B1", "Lab 4", at(WED, 2, "210"));
        offer(aiCourse("EHL", "Ethical Hacking Lab", "EH Lab", d, 1, 2, lab, "#b4c6e7"), a, eh, "EH", "Elective lab", at(THU, 0, "212"));
        offer(aiCourse("CCL", "Cloud Computing Lab", "CC Lab", d, 1, 2, lab, "#b4c6e7"), a, cc, "CC", "Elective lab", at(THU, 0, "309"));

        offer(aiCourse("EH", "Ethical Hacking", "EH", d, 3, 1, lecture, "#f4b084"), a, eh, "EH", "Elective", at(MON, 5, "202"), at(TUE, 4, "202"), at(FRI, 5, "202"));
        offer(aiCourse("CC", "Cloud Computing", "CC", d, 3, 1, lecture, "#f4b084"), a, cc, "CC", "Elective", at(MON, 5, "204"), at(TUE, 4, "204"), at(FRI, 5, "204"));
        offer(aiCourse("OEF", "Open Elective I: Applied Finance", "OE I (App. Fin)", d, 2, 2, lecture, "#d9e1f2"), a, fin, "OE-F", "Open elective", at(TUE, 6, "317"), at(THU, 6, "317"));
        offer(aiCourse("OEH", "Open Elective I: HCI", "OE I (HCI)", d, 2, 2, lecture, "#d9e1f2"), a, hci, "OE-H", "Open elective", at(TUE, 6, "408"), at(THU, 6, "408"));

        offer(aiCourse("SIP", "SIP", "SIP", d, 3, 1, lecture, "#ffe699"), a, sip, null, null, at(MON, 4, "202"), at(TUE, 1, "204"), at(THU, 3, "204"));
        offer(aiCourse("SIPOH", "SIP (OH)", "SIP(OH)", d, 1, 1, lecture, "#ffe699"), a, sip, null, null, at(THU, 5, "202"));
        offer(aiCourse("DL", "Deep Learning", "DL", d, 3, 1, lecture, "#fce4d6"), a, dl, null, null, at(MON, 6, "219"), at(THU, 2, "204"), at(FRI, 4, "204"));
        offer(aiCourse("DLOH", "Deep Learning (OH)", "DL(OH)", d, 1, 1, lecture, "#fce4d6"), a, dl, null, null, at(TUE, 5, "204"));
        offer(aiCourse("IC", "IC", "IC", d, 3, 1, lecture, "#d0cece"), a, ic, null, null, at(TUE, 0, "204"), at(THU, 4, "202"), at(FRI, 1, "219"));
        offer(aiCourse("ICOH", "IC (OH)", "IC(OH)", d, 1, 1, lecture, "#d0cece"), a, ic, null, null, at(FRI, 0, "219"));
        offer(aiCourse("COM1", "Communication 1", "Comm 1", d, 1, 1, lecture, "#ed7d31"), a, com, null, null, at(MON, 7, "219"));
        offer(aiCourse("COM1D", "Communication 1 (double)", "Comm 1", d, 1, 2, lecture, "#ed7d31"), a, com, null, null, at(FRI, 6, "202"));
        return a;
    }

    private static GeneratorService.Pin at(int day, int period, String room) {
        return new GeneratorService.Pin(day, period, room);
    }

    /** Returns the existing course when the code was already created (second batch of the same lab). */
    private Course aiCourse(String code, String name, String shortName, Department d, int perWeek, int block, RoomType type, String color) {
        return courses.findAll().stream().filter(c -> c.getCode().equals(code)).findFirst().orElseGet(() -> {
            Course c = new Course();
            c.setCode(code);
            c.setName(name);
            c.setShortName(shortName);
            c.setDepartment(d);
            c.setSessionsPerWeek(perWeek);
            c.setBlockLength(block);
            c.setRoomType(type);
            c.setColor(color);
            return courses.save(c);
        });
    }

    /** A batch or elective group is half of the section. */
    private void offer(Course c, Section s, Faculty f, String batch, String parallelGroup, GeneratorService.Pin... at) {
        Offering o = new Offering();
        o.setCourse(c);
        o.setSection(s);
        o.setFaculty(f);
        o.setBatch(batch);
        o.setParallelGroup(parallelGroup);
        o.setGroupSize(batch == null ? null : s.getStrength() / 2);
        offerings.save(o);
        pins.put(o.getId(), List.of(at));
    }

    private void seedMainBuilding() {
        Building m = building("MAIN", "Main Building");
        Floor f1 = floor(m, 1, "First floor");
        room(f1, "101", "SIP Lab 1", RoomType.COMPUTER_LAB, 35, 20, 20, 310, 200);
        room(f1, "102", "SIP Lab 2", RoomType.COMPUTER_LAB, 35, 340, 20, 310, 200);
        room(f1, "M-RC", "Reception", RoomType.OFFICE, 10, 660, 20, 320, 200);
        commons(f1, "M1");
        room(f1, "M-LIB", "Library", RoomType.LIBRARY, 100, 20, 320, 650, 220);

        Floor f2 = floor(m, 2, "Second floor");
        room(f2, "202", "Classroom 202", RoomType.LECTURE, 70, 20, 20, 310, 200);
        room(f2, "204", "Classroom 204", RoomType.LECTURE, 70, 340, 20, 310, 200);
        room(f2, "219", "Classroom 219", RoomType.LECTURE, 70, 660, 20, 320, 200);
        commons(f2, "M2");
        room(f2, "209", "Computer Lab 209", RoomType.COMPUTER_LAB, 35, 20, 320, 210, 220);
        room(f2, "210", "Computer Lab 210", RoomType.COMPUTER_LAB, 35, 240, 320, 210, 220);
        room(f2, "212", "Security Lab 212", RoomType.COMPUTER_LAB, 35, 460, 320, 210, 220);

        Floor f3 = floor(m, 3, "Third floor");
        room(f3, "306", "Project Lab 306", RoomType.COMPUTER_LAB, 35, 20, 20, 310, 200);
        room(f3, "309", "Cloud Lab 309", RoomType.COMPUTER_LAB, 65, 340, 20, 310, 200);
        room(f3, "317", "Classroom 317", RoomType.LECTURE, 40, 660, 20, 320, 200);
        commons(f3, "M3");
        room(f3, "M-AIML", "AIML Department", RoomType.OFFICE, 15, 20, 320, 650, 220);

        Floor f4 = floor(m, 4, "Fourth floor");
        room(f4, "408", "Classroom 408", RoomType.LECTURE, 40, 20, 20, 310, 200);
        room(f4, "M-SEM", "Seminar Hall", RoomType.SEMINAR, 150, 340, 20, 640, 200);
        commons(f4, "M4");
        room(f4, "M-CAF", "Cafeteria", RoomType.CAFETERIA, 120, 20, 320, 650, 220);
    }

    private void seedBuildings() {
        Building a = building("ARY", "Aryabhata Block");
        Building r = building("RAM", "Raman Block");

        Floor a0 = floor(a, 0, "Ground floor");
        room(a0, "A-LIB", "Central Library", RoomType.LIBRARY, 120, 20, 20, 300, 200);
        room(a0, "A-001", "Lecture Hall 1", RoomType.LECTURE, 70, 330, 20, 200, 200);
        room(a0, "A-002", "Lecture Hall 2", RoomType.LECTURE, 70, 540, 20, 200, 200);
        room(a0, "A-ADM", "Admissions", RoomType.OFFICE, 10, 750, 20, 230, 200);
        commons(a0, "A0");
        room(a0, "A-CAF", "Cafeteria", RoomType.CAFETERIA, 150, 20, 320, 300, 220);
        room(a0, "A-SEM", "Seminar Hall", RoomType.SEMINAR, 200, 330, 320, 340, 220);

        Floor a1 = floor(a, 1, "First floor");
        room(a1, "A-101", "Lecture Hall 3", RoomType.LECTURE, 65, 20, 20, 230, 200);
        room(a1, "A-102", "Lecture Hall 4", RoomType.LECTURE, 65, 260, 20, 230, 200);
        room(a1, "A-103", "Lecture Hall 5", RoomType.LECTURE, 60, 500, 20, 230, 200);
        room(a1, "A-HOD1", "CSE Department", RoomType.OFFICE, 12, 740, 20, 240, 200);
        commons(a1, "A1");
        room(a1, "A-L11", "Computer Lab 1", RoomType.COMPUTER_LAB, 65, 20, 320, 320, 220);
        room(a1, "A-L12", "Computer Lab 2", RoomType.COMPUTER_LAB, 60, 350, 320, 320, 220);

        Floor a2 = floor(a, 2, "Second floor");
        room(a2, "A-201", "Lecture Hall 6", RoomType.LECTURE, 60, 20, 20, 310, 200);
        room(a2, "A-202", "Lecture Hall 7", RoomType.LECTURE, 60, 340, 20, 310, 200);
        room(a2, "A-FAC", "Faculty Lounge", RoomType.OFFICE, 20, 660, 20, 320, 200);
        commons(a2, "A2");
        room(a2, "A-L21", "Computer Lab 3", RoomType.COMPUTER_LAB, 60, 20, 320, 320, 220);
        room(a2, "A-203", "Tutorial Room", RoomType.LECTURE, 50, 350, 320, 320, 220);

        Floor r0 = floor(r, 0, "Ground floor");
        room(r0, "R-W01", "Mechanical Workshop", RoomType.MECHANICAL_LAB, 60, 20, 20, 460, 200);
        room(r0, "R-W02", "Fluid Lab", RoomType.MECHANICAL_LAB, 55, 490, 20, 490, 200);
        commons(r0, "R0");
        room(r0, "R-001", "Lecture Hall 8", RoomType.LECTURE, 60, 20, 320, 320, 220);
        room(r0, "R-002", "Lecture Hall 9", RoomType.LECTURE, 55, 350, 320, 320, 220);

        Floor r1 = floor(r, 1, "First floor");
        room(r1, "R-E11", "Electronics Lab 1", RoomType.ELECTRONICS_LAB, 60, 20, 20, 310, 200);
        room(r1, "R-E12", "Electronics Lab 2", RoomType.ELECTRONICS_LAB, 60, 340, 20, 310, 200);
        room(r1, "R-101", "Lecture Hall 10", RoomType.LECTURE, 60, 660, 20, 320, 200);
        commons(r1, "R1");
        room(r1, "R-HOD", "ECE Department", RoomType.OFFICE, 12, 20, 320, 320, 220);
        room(r1, "R-102", "MBA Classroom", RoomType.LECTURE, 50, 350, 320, 320, 220);
    }

    /** Corridor, stairs and washroom in the same place on every floor. */
    private void commons(Floor f, String tag) {
        room(f, tag + "-COR", "Corridor", RoomType.CORRIDOR, 0, 20, 230, 960, 80);
        room(f, tag + "-STR", "Stairs", RoomType.STAIRS, 0, 680, 320, 145, 220);
        room(f, tag + "-WC", "Washroom", RoomType.WASHROOM, 0, 835, 320, 145, 220);
    }

    private Department dept(String code, String name, String color) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setColor(color);
        return departments.save(d);
    }

    private Building building(String code, String name) {
        Building b = new Building();
        b.setCode(code);
        b.setName(name);
        return buildings.save(b);
    }

    private Floor floor(Building b, int level, String name) {
        Floor f = new Floor();
        f.setBuilding(b);
        f.setLevel(level);
        f.setName(name);
        return floors.save(f);
    }

    private void room(Floor f, String code, String name, RoomType type, int capacity, int x, int y, int w, int h) {
        Room r = new Room();
        r.setFloor(f);
        r.setCode(code);
        r.setName(name);
        r.setType(type);
        r.setCapacity(capacity);
        r.setPosX(x);
        r.setPosY(y);
        r.setWidth(w);
        r.setHeight(h);
        rooms.save(r);
    }

    private Faculty fac(String code, String name, Department d) {
        Faculty f = new Faculty();
        f.setCode(code);
        f.setName(name);
        f.setDepartment(d);
        return faculty.save(f);
    }

    private Section sec(String name, Department d, int semester, int strength) {
        Section s = new Section();
        s.setName(name);
        s.setDepartment(d);
        s.setSemester(semester);
        s.setStrength(strength);
        s.setDivision(name.substring(name.length() - 1));
        return sections.save(s);
    }

    private void theory(String code, String name, Department d, int perWeek, Faculty f, List<Section> to) {
        course(code, name, d, perWeek, 1, RoomType.LECTURE, f, to);
    }

    private void lab(String code, String name, Department d, RoomType type, Faculty f, List<Section> to) {
        course(code, name, d, 1, 2, type, f, to);
    }

    private void course(String code, String name, Department d, int perWeek, int block, RoomType type, Faculty f, List<Section> to) {
        Course c = new Course();
        c.setCode(code);
        c.setName(name);
        c.setShortName(name);
        c.setColor(COLORS[(int) (courses.count() % COLORS.length)]);
        c.setDepartment(d);
        c.setSessionsPerWeek(perWeek);
        c.setBlockLength(block);
        c.setRoomType(type);
        courses.save(c);
        for (Section s : to) {
            Offering o = new Offering();
            o.setCourse(c);
            o.setSection(s);
            o.setFaculty(f);
            offerings.save(o);
        }
    }

    private void block(Faculty f, int day, int period) {
        Unavailability u = new Unavailability();
        u.setFaculty(f);
        u.setDay(day);
        u.setPeriod(period);
        unavailability.save(u);
    }
}
