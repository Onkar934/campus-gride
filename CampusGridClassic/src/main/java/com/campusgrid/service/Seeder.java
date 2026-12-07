package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.MasterDao;
import com.campusgrid.dao.MasterDaoImpl;
import com.campusgrid.dao.RoleDao;
import com.campusgrid.dao.RoleDaoImpl;
import com.campusgrid.dao.Schema;
import com.campusgrid.model.Faculty;
import com.campusgrid.model.MasterType;
import com.campusgrid.model.Permissions;
import com.campusgrid.model.Role;
import com.campusgrid.service.GeneratorService.Pin;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * First start on an empty database: creates the tables and the roles, then either the sample university with demo
 * accounts, or (DEMO_DATA=false) a single administrator whose password comes from ADMIN_PASSWORD.
 */
public class Seeder {
    private static final String LECTURE = "LECTURE", COMPUTER_LAB = "COMPUTER_LAB", ELECTRONICS_LAB = "ELECTRONICS_LAB",
            MECHANICAL_LAB = "MECHANICAL_LAB", SEMINAR = "SEMINAR", OFFICE = "OFFICE", LIBRARY = "LIBRARY", CAFETERIA = "CAFETERIA",
            WASHROOM = "WASHROOM", STAIRS = "STAIRS", CORRIDOR = "CORRIDOR";

    private final MasterDao master = new MasterDaoImpl();
    private final RoleDao roles = new RoleDaoImpl();
    private final DataDao data = new DataDaoImpl();
    private final UserService userService = new UserService();
    /** Slots of the AIML sheet, kept exactly as printed when the sample timetable is built. */
    private final Map<Long, List<Pin>> pins = new HashMap<Long, List<Pin>>();
    private final Map<Long, Integer> strengths = new HashMap<Long, Integer>();
    private long aimlDept;

    public void run() throws SQLException {
        Schema.create();
        if (roles.count() > 0) return;
        boolean demo = !"false".equalsIgnoreCase(System.getenv("DEMO_DATA"));
        seedRoles();
        seedPeriods();
        if (demo) seedUniversity();
        else seedAdminOnly();
        if (demo) {
            GeneratorService generator = new GeneratorService();
            GeneratorService.Report report = generator.generate("Odd Semester 2026", "system", pins);
            if (report.placed == report.total) new TimetableService().publish(systemUser(), report.timetableId);
            System.out.println("Sample timetable: " + report.placed + "/" + report.total + " classes placed, quality " + report.quality);
        }
    }

    /** A pretend signed-in administrator for the steps the application does by itself. */
    private com.campusgrid.model.LoginUser systemUser() {
        com.campusgrid.model.User u = new com.campusgrid.model.User();
        u.setUsername("system");
        u.setFullName("System");
        return new com.campusgrid.model.LoginUser(u, roles.findByName("ADMIN"));
    }

    // ------------------------------------------------------------------ roles

    private void seedRoles() {
        role("ADMIN", "Administrator", "#E5386D", Permissions.names());
        role("COORDINATOR", "Timetable Coordinator", "#8a1f3d", Arrays.asList(Permissions.TIMETABLE_VIEW_ALL, Permissions.TIMETABLE_GENERATE,
                Permissions.TIMETABLE_EDIT, Permissions.TIMETABLE_PUBLISH, Permissions.REPORT_EXPORT, Permissions.FLOORPLAN_VIEW,
                Permissions.FLOORPLAN_EDIT, Permissions.MASTER_MANAGE));
        role("HOD", "Head of Department", "#0A7FD9", Arrays.asList(Permissions.TIMETABLE_VIEW_ALL, Permissions.TIMETABLE_VIEW_OWN,
                Permissions.TIMETABLE_EDIT, Permissions.REPORT_EXPORT, Permissions.FLOORPLAN_VIEW, Permissions.AVAILABILITY_EDIT_OWN));
        role("FACULTY", "Faculty", "#0B8F6A", Arrays.asList(Permissions.TIMETABLE_VIEW_OWN, Permissions.REPORT_EXPORT,
                Permissions.FLOORPLAN_VIEW, Permissions.AVAILABILITY_EDIT_OWN));
        role("STUDENT", "Student", "#C26A00", Arrays.asList(Permissions.TIMETABLE_VIEW_OWN, Permissions.FLOORPLAN_VIEW));
    }

    private void role(String name, String label, String color, List<String> permissions) {
        Role r = new Role();
        r.setName(name);
        r.setLabel(label);
        r.setColor(color);
        r.setPermissions(new ArrayList<String>(permissions));
        roles.insert(r);
    }

    private void seedAdminOnly() {
        String password = System.getenv("ADMIN_PASSWORD") == null ? "" : System.getenv("ADMIN_PASSWORD");
        if (password.length() < 8) throw new IllegalStateException("Set ADMIN_PASSWORD (8+ characters) to create the first administrator");
        user("admin", password, "Administrator", "ADMIN", null, null, null);
    }

    private void user(String username, String password, String fullName, String role, Long department, Long faculty, Long section) {
        userService.create(username, password, fullName, role, department, faculty, section);
    }

    private void seedPeriods() {
        String[][] p = {{"09:00", "10:00", null}, {"10:00", "11:00", "Tea Break"}, {"11:15", "12:15", null}, {"12:15", "13:15", "Lunch"},
                {"14:00", "15:00", null}, {"15:00", "16:00", null}, {"16:00", "17:00", null}, {"17:00", "18:00", null}};
        for (int i = 0; i < p.length; i++) {
            master.insert(MasterType.of("periods"), values("ordinal_no", Integer.valueOf(i), "label", "P" + (i + 1), "start_time", p[i][0],
                    "end_time", p[i][1], "break_after", p[i][2]));
        }
    }

    // ------------------------------------------------------------------ sample university

    private void seedUniversity() {
        long cse = dept("CSE", "B.Tech CSE", "#8a1f3d");
        long ece = dept("ECE", "B.Tech ECE", "#0A7FD9");
        long mec = dept("MEC", "B.Tech Mechanical", "#C26A00");
        long mba = dept("MBA", "MBA", "#E5386D");

        seedBuildings();
        long aiml = seedAiml();

        long anita = fac("CS01", "Dr. Anita Deshmukh", cse);
        long rahul = fac("CS02", "Prof. Rahul Kulkarni", cse);
        long sneha = fac("CS03", "Prof. Sneha Iyer", cse);
        long vikram = fac("CS04", "Dr. Vikram Nair", cse);
        long meera = fac("CS05", "Prof. Meera Joshi", cse);
        long arjun = fac("CS06", "Prof. Arjun Rao", cse);
        long kavita = fac("EC01", "Dr. Kavita Menon", ece);
        long sanjay = fac("EC02", "Prof. Sanjay Patil", ece);
        long pooja = fac("EC03", "Prof. Pooja Reddy", ece);
        long nikhil = fac("EC04", "Prof. Nikhil Shah", ece);
        long ramesh = fac("ME01", "Dr. Ramesh Gupta", mec);
        long divya = fac("ME02", "Prof. Divya Pillai", mec);
        long imran = fac("ME03", "Prof. Imran Sheikh", mec);
        long leela = fac("MB01", "Dr. Leela Krishnan", mba);
        long farhan = fac("MB02", "Prof. Farhan Ali", mba);

        long cse3a = sec("CSE-3A", cse, 3, 60);
        long cse3b = sec("CSE-3B", cse, 3, 58);
        long cse5a = sec("CSE-5A", cse, 5, 55);
        long ece3a = sec("ECE-3A", ece, 3, 60);
        long ece5a = sec("ECE-5A", ece, 5, 48);
        long mec3a = sec("MEC-3A", mec, 3, 50);
        long mba1a = sec("MBA-1A", mba, 1, 45);

        List<Long> s3 = Arrays.asList(cse3a, cse3b), s5 = Arrays.asList(cse5a), e3 = Arrays.asList(ece3a), e5 = Arrays.asList(ece5a), m3 = Arrays.asList(mec3a), b1 = Arrays.asList(mba1a);
        theory("CS301", "Data Structures", cse, 4, anita, s3);
        theory("CS302", "Database Systems", cse, 3, rahul, s3);
        theory("CS303", "Discrete Mathematics", cse, 3, sneha, s3);
        theory("CS304", "Java Programming", cse, 3, vikram, s3);
        theory("CS305", "Digital Logic", cse, 3, meera, s3);
        lab("CS351", "Data Structures Lab", cse, COMPUTER_LAB, anita, s3);
        lab("CS352", "Database Lab", cse, COMPUTER_LAB, rahul, s3);
        theory("CS501", "Operating Systems", cse, 4, arjun, s5);
        theory("CS502", "Computer Networks", cse, 3, meera, s5);
        theory("CS503", "Enterprise Java", cse, 3, vikram, s5);
        theory("CS504", "Machine Learning", cse, 3, sneha, s5);
        theory("CS505", "Software Engineering", cse, 3, arjun, s5);
        lab("CS551", "Enterprise Java Lab", cse, COMPUTER_LAB, vikram, s5);
        lab("CS552", "Networks Lab", cse, COMPUTER_LAB, meera, s5);

        theory("EC301", "Signals and Systems", ece, 4, kavita, e3);
        theory("EC302", "Analog Electronics", ece, 3, sanjay, e3);
        theory("EC303", "Network Theory", ece, 3, pooja, e3);
        theory("EC304", "Digital Electronics", ece, 3, nikhil, e3);
        theory("EC305", "Electromagnetics", ece, 3, kavita, e3);
        lab("EC351", "Analog Lab", ece, ELECTRONICS_LAB, sanjay, e3);
        lab("EC352", "Digital Lab", ece, ELECTRONICS_LAB, nikhil, e3);
        theory("EC501", "Digital Communication", ece, 4, pooja, e5);
        theory("EC502", "VLSI Design", ece, 3, nikhil, e5);
        theory("EC503", "Microcontrollers", ece, 3, sanjay, e5);
        theory("EC504", "Control Systems", ece, 3, kavita, e5);
        lab("EC551", "VLSI Lab", ece, ELECTRONICS_LAB, nikhil, e5);
        lab("EC552", "Microcontroller Lab", ece, ELECTRONICS_LAB, sanjay, e5);

        theory("ME301", "Thermodynamics", mec, 4, ramesh, m3);
        theory("ME302", "Fluid Mechanics", mec, 3, divya, m3);
        theory("ME303", "Manufacturing Process", mec, 3, imran, m3);
        theory("ME304", "Material Science", mec, 3, ramesh, m3);
        theory("ME305", "Kinematics", mec, 3, divya, m3);
        lab("ME351", "Fluid Mechanics Lab", mec, MECHANICAL_LAB, divya, m3);
        lab("ME352", "Workshop", mec, MECHANICAL_LAB, imran, m3);

        theory("MB101", "Principles of Management", mba, 4, leela, b1);
        theory("MB102", "Financial Accounting", mba, 3, farhan, b1);
        theory("MB103", "Marketing", mba, 3, leela, b1);
        theory("MB104", "Managerial Economics", mba, 3, farhan, b1);
        lab("MB151", "Business Analytics Lab", mba, COMPUTER_LAB, farhan, b1);

        for (int[] slot : new int[][] {{0, 0}, {0, 1}, {4, 5}, {4, 6}}) block(anita, slot[0], slot[1]);
        for (int p = 4; p < 7; p++) block(kavita, 2, p);
        block(leela, 1, 0);

        user("admin", "Admin@123", "Priya Sharma", "ADMIN", null, null, null);
        user("coordinator", "Coord@123", "Suresh Pawar", "COORDINATOR", null, null, null);
        user("hod", "Hod@12345", "Dr. Neha Kapoor", "HOD", Long.valueOf(aimlDept), Long.valueOf(facultyNamed("AI01")), null);
        user("faculty", "Faculty@123", "Bhavika Patil", "FACULTY", null, Long.valueOf(facultyNamed("AI04")), null);
        user("student", "Student@123", "Aarav Mehta", "STUDENT", null, null, Long.valueOf(aiml));
        // Every AIML teacher on the sheet can sign in with their own name (except the HOD, who has the hod account)
        for (Faculty f : data.faculty()) {
            if (f.getCode().startsWith("AI") && !f.getCode().equals("AI01")) {
                user(UserService.loginName(f.getName()), "Faculty@123", f.getName(), "FACULTY", null, Long.valueOf(f.getId()), null);
            }
        }
    }

    private static final String[] COLORS = {"#e6deff", "#ffd9e4", "#d9e9ff", "#d3f5e6", "#ffe9c2", "#d5f3f7", "#fbdcf8", "#e7f4c8", "#ffdfd1", "#dfe1fb"};
    private static final int MON = 0, TUE = 1, WED = 2, THU = 3, FRI = 4;

    private long facultyNamed(String code) {
        for (Faculty f : data.faculty()) if (f.getCode().equals(code)) return f.getId();
        throw new IllegalStateException("No faculty " + code);
    }

    /**
     * B.Tech AIML, Sem V, exactly as on the printed sheet, with the faculty names it gives. Where the sheet names no
     * teacher (DL, DL(OH), OE I (HCI), the second room of Mini Project and of the EH/CC pair) a sample name is used,
     * because one teacher cannot be in two rooms at once. Change those under Academic data.
     */
    private long seedAiml() {
        long d = dept("AIML", "B.Tech AIML", "#0B8F6A");
        aimlDept = d;
        seedMainBuilding();
        long a = sec("AIML-5A", d, 5, 60);

        long dl = fac("AI01", "Dr. Neha Kapoor", d);
        long fsd = fac("AI02", "Anand Shimpi", d);
        long sip = fac("AI03", "Stuti Ahuja", d);
        long ic = fac("AI04", "Bhavika Patil", d);
        long eh = fac("AI05", "Mahesh Patil", d);
        long cc = fac("AI06", "Prof. Manish Tiwari", d);
        long com = fac("AI07", "Rohit Sharma", d);
        long fin = fac("AI08", "Kunal Saha", d);
        long hci = fac("AI09", "Prof. Tanvi Sawant", d);
        long guide2 = fac("AI10", "Prof. Yash Chavan", d);
        long dlLab = fac("AI11", "Shivangi Mehta", d);
        long guide = fac("AI12", "Pavan Kumar", d);

        String lecture = LECTURE, lab = COMPUTER_LAB;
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

    private static Pin at(int day, int period, String room) {
        return new Pin(day, period, room);
    }

    /** Returns the existing course when the code was already created (second batch of the same lab). */
    private long aiCourse(String code, String name, String shortName, long dept, int perWeek, int block, String type, String color) {
        for (Map<String, Object> c : master.list(MasterType.of("courses"))) {
            if (code.equals(c.get("code"))) return ((Long) c.get("id")).longValue();
        }
        return master.insert(MasterType.of("courses"), values("code", code, "name", name, "short_name", shortName, "color", color,
                "department_id", Long.valueOf(dept), "sessions_per_week", Integer.valueOf(perWeek), "block_length", Integer.valueOf(block), "room_type", type));
    }

    /** A batch or elective group is half of the section. */
    private void offer(long course, long section, long faculty, String batch, String parallelGroup, Pin... at) {
        Integer groupSize = batch == null ? null : Integer.valueOf(strengths.get(Long.valueOf(section)).intValue() / 2);
        long id = master.insert(MasterType.of("offerings"), values("section_id", Long.valueOf(section), "course_id", Long.valueOf(course),
                "faculty_id", Long.valueOf(faculty), "batch", batch, "parallel_group", parallelGroup, "group_size", groupSize));
        pins.put(Long.valueOf(id), Arrays.asList(at));
    }

    private void seedMainBuilding() {
        long m = building("MAIN", "Main Building");
        long f1 = floor(m, 1, "First floor");
        room(f1, "101", "SIP Lab 1", COMPUTER_LAB, 35, 20, 20, 310, 200);
        room(f1, "102", "SIP Lab 2", COMPUTER_LAB, 35, 340, 20, 310, 200);
        room(f1, "M-RC", "Reception", OFFICE, 10, 660, 20, 320, 200);
        commons(f1, "M1");
        room(f1, "M-LIB", "Library", LIBRARY, 100, 20, 320, 650, 220);

        long f2 = floor(m, 2, "Second floor");
        room(f2, "202", "Classroom 202", LECTURE, 70, 20, 20, 310, 200);
        room(f2, "204", "Classroom 204", LECTURE, 70, 340, 20, 310, 200);
        room(f2, "219", "Classroom 219", LECTURE, 70, 660, 20, 320, 200);
        commons(f2, "M2");
        room(f2, "209", "Computer Lab 209", COMPUTER_LAB, 35, 20, 320, 210, 220);
        room(f2, "210", "Computer Lab 210", COMPUTER_LAB, 35, 240, 320, 210, 220);
        room(f2, "212", "Security Lab 212", COMPUTER_LAB, 35, 460, 320, 210, 220);

        long f3 = floor(m, 3, "Third floor");
        room(f3, "306", "Project Lab 306", COMPUTER_LAB, 35, 20, 20, 310, 200);
        room(f3, "309", "Cloud Lab 309", COMPUTER_LAB, 65, 340, 20, 310, 200);
        room(f3, "317", "Classroom 317", LECTURE, 40, 660, 20, 320, 200);
        commons(f3, "M3");
        room(f3, "M-AIML", "AIML Department", OFFICE, 15, 20, 320, 650, 220);

        long f4 = floor(m, 4, "Fourth floor");
        room(f4, "408", "Classroom 408", LECTURE, 40, 20, 20, 310, 200);
        room(f4, "M-SEM", "Seminar Hall", SEMINAR, 150, 340, 20, 640, 200);
        commons(f4, "M4");
        room(f4, "M-CAF", "Cafeteria", CAFETERIA, 120, 20, 320, 650, 220);
    }

    private void seedBuildings() {
        long a = building("ARY", "Aryabhata Block");
        long r = building("RAM", "Raman Block");

        long a0 = floor(a, 0, "Ground floor");
        room(a0, "A-LIB", "Central Library", LIBRARY, 120, 20, 20, 300, 200);
        room(a0, "A-001", "Lecture Hall 1", LECTURE, 70, 330, 20, 200, 200);
        room(a0, "A-002", "Lecture Hall 2", LECTURE, 70, 540, 20, 200, 200);
        room(a0, "A-ADM", "Admissions", OFFICE, 10, 750, 20, 230, 200);
        commons(a0, "A0");
        room(a0, "A-CAF", "Cafeteria", CAFETERIA, 150, 20, 320, 300, 220);
        room(a0, "A-SEM", "Seminar Hall", SEMINAR, 200, 330, 320, 340, 220);

        long a1 = floor(a, 1, "First floor");
        room(a1, "A-101", "Lecture Hall 3", LECTURE, 65, 20, 20, 230, 200);
        room(a1, "A-102", "Lecture Hall 4", LECTURE, 65, 260, 20, 230, 200);
        room(a1, "A-103", "Lecture Hall 5", LECTURE, 60, 500, 20, 230, 200);
        room(a1, "A-HOD1", "CSE Department", OFFICE, 12, 740, 20, 240, 200);
        commons(a1, "A1");
        room(a1, "A-L11", "Computer Lab 1", COMPUTER_LAB, 65, 20, 320, 320, 220);
        room(a1, "A-L12", "Computer Lab 2", COMPUTER_LAB, 60, 350, 320, 320, 220);

        long a2 = floor(a, 2, "Second floor");
        room(a2, "A-201", "Lecture Hall 6", LECTURE, 60, 20, 20, 310, 200);
        room(a2, "A-202", "Lecture Hall 7", LECTURE, 60, 340, 20, 310, 200);
        room(a2, "A-FAC", "Faculty Lounge", OFFICE, 20, 660, 20, 320, 200);
        commons(a2, "A2");
        room(a2, "A-L21", "Computer Lab 3", COMPUTER_LAB, 60, 20, 320, 320, 220);
        room(a2, "A-203", "Tutorial Room", LECTURE, 50, 350, 320, 320, 220);

        long r0 = floor(r, 0, "Ground floor");
        room(r0, "R-W01", "Mechanical Workshop", MECHANICAL_LAB, 60, 20, 20, 460, 200);
        room(r0, "R-W02", "Fluid Lab", MECHANICAL_LAB, 55, 490, 20, 490, 200);
        commons(r0, "R0");
        room(r0, "R-001", "Lecture Hall 8", LECTURE, 60, 20, 320, 320, 220);
        room(r0, "R-002", "Lecture Hall 9", LECTURE, 55, 350, 320, 320, 220);

        long r1 = floor(r, 1, "First floor");
        room(r1, "R-E11", "Electronics Lab 1", ELECTRONICS_LAB, 60, 20, 20, 310, 200);
        room(r1, "R-E12", "Electronics Lab 2", ELECTRONICS_LAB, 60, 340, 20, 310, 200);
        room(r1, "R-101", "Lecture Hall 10", LECTURE, 60, 660, 20, 320, 200);
        commons(r1, "R1");
        room(r1, "R-HOD", "ECE Department", OFFICE, 12, 20, 320, 320, 220);
        room(r1, "R-102", "MBA Classroom", LECTURE, 50, 350, 320, 320, 220);
    }

    /** Corridor, stairs and washroom in the same place on every floor. */
    private void commons(long f, String tag) {
        room(f, tag + "-COR", "Corridor", CORRIDOR, 0, 20, 230, 960, 80);
        room(f, tag + "-STR", "Stairs", STAIRS, 0, 680, 320, 145, 220);
        room(f, tag + "-WC", "Washroom", WASHROOM, 0, 835, 320, 145, 220);
    }

    private static Map<String, Object> values(Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (int i = 0; i < keyValues.length; i += 2) m.put((String) keyValues[i], keyValues[i + 1]);
        return m;
    }

    private long dept(String code, String name, String color) {
        return master.insert(MasterType.of("departments"), values("code", code, "name", name, "color", color));
    }

    private long building(String code, String name) {
        return master.insert(MasterType.of("buildings"), values("code", code, "name", name));
    }

    private long floor(long building, int level, String name) {
        return master.insert(MasterType.of("floors"), values("building_id", Long.valueOf(building), "level_no", Integer.valueOf(level), "name", name));
    }

    private void room(long floor, String code, String name, String type, int capacity, int x, int y, int w, int h) {
        data.insertRoom(code, name, type, capacity, floor, x, y, w, h);
    }

    private long fac(String code, String name, long dept) {
        return master.insert(MasterType.of("faculty"), values("code", code, "name", name, "department_id", Long.valueOf(dept),
                "max_per_day", Integer.valueOf(5), "max_per_week", Integer.valueOf(18)));
    }

    private long sec(String name, long dept, int semester, int strength) {
        long id = master.insert(MasterType.of("sections"), values("name", name, "department_id", Long.valueOf(dept), "semester", Integer.valueOf(semester),
                "strength", Integer.valueOf(strength), "division", name.substring(name.length() - 1)));
        strengths.put(Long.valueOf(id), Integer.valueOf(strength));
        return id;
    }

    private void theory(String code, String name, long dept, int perWeek, long faculty, List<Long> to) {
        course(code, name, dept, perWeek, 1, LECTURE, faculty, to);
    }

    private void lab(String code, String name, long dept, String type, long faculty, List<Long> to) {
        course(code, name, dept, 1, 2, type, faculty, to);
    }

    private void course(String code, String name, long dept, int perWeek, int block, String type, long faculty, List<Long> to) {
        long id = master.insert(MasterType.of("courses"), values("code", code, "name", name, "short_name", name,
                "color", COLORS[data.count("courses") % COLORS.length], "department_id", Long.valueOf(dept),
                "sessions_per_week", Integer.valueOf(perWeek), "block_length", Integer.valueOf(block), "room_type", type));
        for (Long s : to) {
            master.insert(MasterType.of("offerings"), values("section_id", s, "course_id", Long.valueOf(id), "faculty_id", Long.valueOf(faculty),
                    "batch", null, "parallel_group", null, "group_size", null));
        }
    }

    private void block(long faculty, int day, int period) {
        List<com.campusgrid.model.Unavailability> list = data.unavailabilityOf(faculty);
        List<com.campusgrid.model.Unavailability> all = new ArrayList<com.campusgrid.model.Unavailability>(list);
        all.add(new com.campusgrid.model.Unavailability(faculty, day, period));
        data.replaceUnavailability(faculty, all);
    }
}
