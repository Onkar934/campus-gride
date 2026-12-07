package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.TimetableDao;
import com.campusgrid.dao.TimetableDaoImpl;
import com.campusgrid.model.Entry;
import com.campusgrid.model.Faculty;
import com.campusgrid.model.Offering;
import com.campusgrid.model.Period;
import com.campusgrid.model.Room;
import com.campusgrid.model.RoomTypes;
import com.campusgrid.model.Timetable;
import com.campusgrid.model.Unavailability;
import com.campusgrid.solver.Problem;
import com.campusgrid.solver.Solution;
import com.campusgrid.solver.TimetableSolver;
import com.campusgrid.util.Clock;
import com.campusgrid.util.Json;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns database rows into a Problem, runs the solver and stores the result as a draft. */
public class GeneratorService {
    private static final int IMPROVE_STEPS = 60000;
    private static final int RESTARTS = 3;

    private final DataDao data = new DataDaoImpl();
    private final TimetableDao timetables = new TimetableDaoImpl();

    /** What a run produced, for the browser. */
    public static class Report implements Json.JsonSource {
        public long timetableId;
        public int placed;
        public int total;
        public int quality;
        public long tookMs;
        public List<String> warnings;
        public List<String> unplaced;

        public Map<String, Object> toJson() {
            return Json.map("timetableId", timetableId, "placed", placed, "total", total, "quality", quality, "tookMs", tookMs,
                    "warnings", warnings, "unplaced", unplaced);
        }
    }

    /** A class that must go in an exact slot and room. */
    public static class Pin {
        final int day;
        final int period;
        final String room;

        public Pin(int day, int period, String room) {
            this.day = day;
            this.period = period;
            this.room = room;
        }
    }

    /** owners.get(session) lists the offering behind each part of that session. */
    private static class Input {
        Problem problem;
        List<List<Offering>> owners = new ArrayList<List<Offering>>();
        List<Room> rooms;
        List<String> warnings = new ArrayList<String>();
    }

    public Report generate(String name, String username) {
        return generate(name, username, new HashMap<Long, List<Pin>>());
    }

    /**
     * One run at a time: a run is CPU heavy and two would race for the same data.
     *
     * @param pins per offering id, the exact slot of its 1st, 2nd, ... weekly session
     */
    public Report generate(String name, String username, Map<Long, List<Pin>> pins) {
        synchronized (TimetableService.LOCK) {
            long t0 = System.currentTimeMillis();
            Input in = load(pins);
            if (in.problem.sessions().isEmpty()) throw new IllegalArgumentException("Add course offerings before generating");

            Solution best = null;
            long seed = System.nanoTime();
            for (int i = 0; i < RESTARTS; i++) {
                Solution s = new TimetableSolver(in.problem, seed + i, IMPROVE_STEPS).solve();
                if (best == null || s.placed() > best.placed() || s.placed() == best.placed() && s.quality() > best.quality()) best = s;
            }
            long took = System.currentTimeMillis() - t0;
            return save(name, username, in, best, took);
        }
    }

    private Input load(Map<Long, List<Pin>> pins) {
        List<Period> ps = data.periods();
        List<Room> rs = new ArrayList<Room>();
        for (Room r : data.rooms()) if (r.isTeaching()) rs.add(r);
        List<Faculty> fs = data.faculty();
        List<Offering> os = data.offerings();
        Map<Long, Integer> fIdx = new HashMap<Long, Integer>();
        for (Faculty f : fs) fIdx.put(Long.valueOf(f.getId()), Integer.valueOf(fIdx.size()));
        Map<Long, Integer> secIdx = new LinkedHashMap<Long, Integer>();

        boolean[] breaks = new boolean[ps.size()];
        for (int i = 0; i < breaks.length; i++) breaks[i] = ps.get(i).getBreakAfter() != null;
        boolean[][][] blocked = new boolean[fs.size()][Clock.AUTO_DAYS][ps.size()];
        for (Unavailability u : data.unavailability()) {
            if (u.getDay() < Clock.AUTO_DAYS && u.getPeriod() < ps.size()) blocked[fIdx.get(Long.valueOf(u.getFacultyId())).intValue()][u.getDay()][u.getPeriod()] = true;
        }

        Input in = new Input();
        List<Problem.Session> sessions = new ArrayList<Problem.Session>();
        Map<Long, Integer> facLoad = new HashMap<Long, Integer>();
        Map<Long, Integer> secLoad = new HashMap<Long, Integer>();
        // Offerings that share a parallel group become one session with several parts
        Map<String, List<Offering>> bundles = new LinkedHashMap<String, List<Offering>>();
        for (Offering o : os) {
            String key = o.getParallelGroup() == null ? "o" + o.getId() : o.getSectionId() + "|" + o.getParallelGroup();
            List<Offering> list = bundles.get(key);
            if (list == null) {
                list = new ArrayList<Offering>();
                bundles.put(key, list);
            }
            list.add(o);
        }
        Map<String, Integer> roomIdx = new HashMap<String, Integer>();
        for (Room r : rs) roomIdx.put(r.getCode(), Integer.valueOf(roomIdx.size()));

        for (List<Offering> bundle : bundles.values()) {
            Offering first = bundle.get(0);
            Long sectionKey = Long.valueOf(first.getSectionId());
            if (!secIdx.containsKey(sectionKey)) secIdx.put(sectionKey, Integer.valueOf(secIdx.size()));
            int sec = secIdx.get(sectionKey).intValue();
            int weeks = 0;
            int length = 1;
            for (Offering o : bundle) {
                weeks = Math.max(weeks, o.getSessionsPerWeek());
                length = Math.max(length, o.getBlockLength());
            }
            String what = first.getSectionName() + " parallel group " + first.getParallelGroup();
            boolean mixed = false;
            for (Offering o : bundle) if (o.getSessionsPerWeek() != weeks || o.getBlockLength() != length) mixed = true;
            if (mixed) in.warnings.add(what + " mixes courses with different class counts or lengths");
            Set<Long> teachers = new HashSet<Long>();
            for (Offering o : bundle) teachers.add(Long.valueOf(o.getFacultyId()));
            if (teachers.size() < bundle.size()) in.warnings.add(what + " uses the same teacher twice, so it cannot be held at one time");

            for (int nth = 0; nth < weeks; nth++) {
                List<Offering> parts = new ArrayList<Offering>();
                for (Offering o : bundle) if (o.getSessionsPerWeek() > nth) parts.add(o);
                boolean allPinned = true;
                for (Offering o : parts) {
                    List<Pin> mine = pins.get(Long.valueOf(o.getId()));
                    if (mine == null || mine.size() <= nth) allPinned = false;
                }
                int[] fixed = null;
                if (allPinned) {
                    Pin at = pins.get(Long.valueOf(parts.get(0).getId())).get(nth);
                    fixed = new int[2 + parts.size()];
                    fixed[0] = at.day;
                    fixed[1] = at.period;
                    for (int k = 0; k < parts.size(); k++) {
                        fixed[2 + k] = roomIdx.get(pins.get(Long.valueOf(parts.get(k).getId())).get(nth).room).intValue();
                    }
                }
                List<Problem.Part> list = new ArrayList<Problem.Part>();
                for (Offering o : parts) list.add(new Problem.Part(fIdx.get(Long.valueOf(o.getFacultyId())).intValue(), o.size(), o.getRoomType()));
                sessions.add(new Problem.Session((int) first.getCourseId(), sec, list, length, fixed));
                in.owners.add(parts);
                add(secLoad, first.getSectionId(), length);
            }
        }
        for (Offering o : os) {
            add(facLoad, o.getFacultyId(), o.getSessionsPerWeek() * o.getBlockLength());
            boolean seats = false;
            for (Room r : rs) if (r.getType().equals(o.getRoomType()) && r.getCapacity() >= o.size()) seats = true;
            if (!seats) {
                in.warnings.add("No " + RoomTypes.label(o.getRoomType()).toLowerCase() + " seats " + o.size()
                        + " students for " + o.getCourseCode() + " / " + o.getSectionName());
            }
        }
        for (Faculty f : fs) {
            Integer load = facLoad.get(Long.valueOf(f.getId()));
            if (load != null && load.intValue() > f.getMaxPerWeek()) {
                in.warnings.add(f.getName() + " is assigned " + load + " periods, above the weekly limit of " + f.getMaxPerWeek());
            }
        }
        int capacity = ps.size() * Clock.AUTO_DAYS;
        Set<Long> warned = new HashSet<Long>();
        for (Offering o : os) {
            int load = secLoad.get(Long.valueOf(o.getSectionId())).intValue();
            if (load > capacity && warned.add(Long.valueOf(o.getSectionId()))) {
                in.warnings.add(o.getSectionName() + " needs " + load + " periods but the week only has " + capacity);
            }
        }
        List<Problem.RoomSpec> specs = new ArrayList<Problem.RoomSpec>();
        for (Room r : rs) specs.add(new Problem.RoomSpec(r.getType(), r.getCapacity(), (int) r.getFloorId()));
        int[] maxPerDay = new int[fs.size()];
        for (int i = 0; i < maxPerDay.length; i++) maxPerDay[i] = fs.get(i).getMaxPerDay();
        in.problem = new Problem(Clock.AUTO_DAYS, ps.size(), breaks, secIdx.size(), blocked, maxPerDay, specs, sessions);
        in.rooms = rs;
        return in;
    }

    private static void add(Map<Long, Integer> map, long key, int amount) {
        Integer old = map.get(Long.valueOf(key));
        map.put(Long.valueOf(key), Integer.valueOf((old == null ? 0 : old.intValue()) + amount));
    }

    private Report save(String name, String username, Input in, Solution sol, long took) {
        Timetable t = new Timetable();
        t.setName(name);
        t.setCreatedAt(LocalDateTime.now());
        t.setCreatedBy(username);
        t.setPlaced(sol.placed());
        int total = 0;
        for (List<Offering> parts : in.owners) total += parts.size();
        t.setTotal(total);
        t.setQuality(sol.quality());
        t.setTookMs(took);

        List<Entry> list = new ArrayList<Entry>();
        List<String> unplaced = new ArrayList<String>();
        for (int i = 0; i < in.owners.size(); i++) {
            List<Offering> parts = in.owners.get(i);
            for (int k = 0; k < parts.size(); k++) {
                Offering o = parts.get(k);
                if (sol.day()[i] < 0) {
                    unplaced.add(o.getShortName() + " for " + o.getSectionName() + " (" + o.getFacultyName() + ")");
                    continue;
                }
                Entry e = new Entry();
                e.setOfferingId(o.getId());
                e.setRoomId(in.rooms.get(sol.rooms()[i][k]).getId());
                e.setDay(sol.day()[i]);
                e.setPeriod(sol.period()[i]);
                e.setLength(o.getBlockLength());
                list.add(e);
            }
        }
        timetables.saveGenerated(t, list);
        AuditService.log(username, "GENERATE", name + ": placed " + t.getPlaced() + "/" + t.getTotal() + ", quality " + t.getQuality());

        Report r = new Report();
        r.timetableId = t.getId();
        r.placed = t.getPlaced();
        r.total = t.getTotal();
        r.quality = t.getQuality();
        r.tookMs = took;
        r.warnings = in.warnings;
        r.unplaced = unplaced;
        return r;
    }
}
