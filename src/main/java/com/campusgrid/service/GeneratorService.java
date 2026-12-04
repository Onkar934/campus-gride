package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.scheduler.*;
import java.time.LocalDateTime;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Turns database rows into a {@link Problem}, runs the solver and stores the result as a draft. */
@Service
@RequiredArgsConstructor
public class GeneratorService {
    private static final int IMPROVE_STEPS = 60_000;
    private static final int RESTARTS = 3;

    private final OfferingRepository offerings;
    private final RoomRepository rooms;
    private final PeriodRepository periods;
    private final FacultyRepository faculty;
    private final UnavailabilityRepository unavailability;
    private final TimetableRepository timetables;
    private final ScheduleEntryRepository entries;
    private final AuditService audit;
    private final TransactionTemplate tx;

    public record Report(Long timetableId, int placed, int total, int quality, long tookMs, List<String> warnings,
                         List<String> unplaced) {}

    /** A class that must go in an exact slot and room. */
    public record Pin(int day, int period, String room) {}

    /** owners.get(session) lists the offering behind each part of that session. */
    private record Input(Problem problem, List<List<Offering>> owners, List<Room> rooms, List<String> warnings) {}

    public Report generate(String name, String username) {
        return generate(name, username, Map.of());
    }

    /**
     * One run at a time: a run is CPU heavy and two would race for the same data.
     *
     * @param pins per offering id, the exact slot of its 1st, 2nd, ... weekly session
     */
    public synchronized Report generate(String name, String username, Map<Long, List<Pin>> pins) {
        long t0 = System.currentTimeMillis();
        Input in = tx.execute(s -> load(pins));
        if (in.problem().sessions().isEmpty()) throw new IllegalArgumentException("Add course offerings before generating");

        Solution best = null;
        long seed = System.nanoTime();
        for (int i = 0; i < RESTARTS; i++) {
            Solution s = new TimetableSolver(in.problem(), seed + i, IMPROVE_STEPS).solve();
            if (best == null || s.placed() > best.placed() || s.placed() == best.placed() && s.quality() > best.quality()) best = s;
        }
        Solution result = best;
        long took = System.currentTimeMillis() - t0;
        return tx.execute(s -> save(name, username, in, result, took));
    }

    private Input load(Map<Long, List<Pin>> pins) {
        List<Period> ps = periods.findAllByOrderByOrdinalNo();
        List<Room> rs = rooms.findAllFull().stream().filter(r -> r.getType().isTeaching()).toList();
        List<Faculty> fs = faculty.findAll();
        List<Offering> os = offerings.findAllFull();
        Map<Long, Integer> fIdx = new HashMap<>();
        for (Faculty f : fs) fIdx.put(f.getId(), fIdx.size());
        Map<Long, Integer> secIdx = new LinkedHashMap<>();

        boolean[] breaks = new boolean[ps.size()];
        for (int i = 0; i < breaks.length; i++) breaks[i] = ps.get(i).getBreakAfter() != null;
        boolean[][][] blocked = new boolean[fs.size()][Clock.AUTO_DAYS][ps.size()];
        for (Unavailability u : unavailability.findAll()) {
            if (u.getDay() < Clock.AUTO_DAYS && u.getPeriod() < ps.size()) blocked[fIdx.get(u.getFaculty().getId())][u.getDay()][u.getPeriod()] = true;
        }
        List<Problem.Session> sessions = new ArrayList<>();
        List<List<Offering>> owners = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<Long, Integer> facLoad = new HashMap<>();
        Map<Long, Integer> secLoad = new HashMap<>();
        // Offerings that share a parallel group become one session with several parts
        Map<String, List<Offering>> bundles = new LinkedHashMap<>();
        for (Offering o : os) {
            String key = o.getParallelGroup() == null ? "o" + o.getId() : o.getSection().getId() + "|" + o.getParallelGroup();
            bundles.computeIfAbsent(key, k -> new ArrayList<>()).add(o);
        }
        Map<String, Integer> roomIdx = new HashMap<>();
        for (Room r : rs) roomIdx.put(r.getCode(), roomIdx.size());
        for (List<Offering> bundle : bundles.values()) {
            Offering first = bundle.get(0);
            int sec = secIdx.computeIfAbsent(first.getSection().getId(), k -> secIdx.size());
            int weeks = bundle.stream().mapToInt(o -> o.getCourse().getSessionsPerWeek()).max().orElse(0);
            int length = bundle.stream().mapToInt(o -> o.getCourse().getBlockLength()).max().orElse(1);
            String what = first.getSection().getName() + " parallel group " + first.getParallelGroup();
            if (bundle.stream().anyMatch(o -> o.getCourse().getSessionsPerWeek() != weeks || o.getCourse().getBlockLength() != length)) {
                warnings.add(what + " mixes courses with different class counts or lengths");
            }
            if (bundle.stream().map(o -> o.getFaculty().getId()).distinct().count() < bundle.size()) {
                warnings.add(what + " uses the same teacher twice, so it cannot be held at one time");
            }
            for (int i = 0; i < weeks; i++) {
                int nth = i;
                List<Offering> parts = bundle.stream().filter(o -> o.getCourse().getSessionsPerWeek() > nth).toList();
                int[] fixed = null;
                if (parts.stream().allMatch(o -> pins.getOrDefault(o.getId(), List.of()).size() > nth)) {
                    Pin at = pins.get(parts.get(0).getId()).get(nth);
                    fixed = new int[2 + parts.size()];
                    fixed[0] = at.day();
                    fixed[1] = at.period();
                    for (int k = 0; k < parts.size(); k++) fixed[2 + k] = roomIdx.get(pins.get(parts.get(k).getId()).get(nth).room());
                }
                sessions.add(new Problem.Session(first.getCourse().getId().intValue(), sec, parts.stream()
                        .map(o -> new Problem.Part(fIdx.get(o.getFaculty().getId()), o.size(), o.getCourse().getRoomType().name())).toList(), length, fixed));
                owners.add(parts);
                secLoad.merge(first.getSection().getId(), length, Integer::sum);
            }
        }
        for (Offering o : os) {
            Course c = o.getCourse();
            int load = c.getSessionsPerWeek() * c.getBlockLength();
            facLoad.merge(o.getFaculty().getId(), load, Integer::sum);
            if (rs.stream().noneMatch(r -> r.getType() == c.getRoomType() && r.getCapacity() >= o.size())) {
                warnings.add("No " + c.getRoomType().getLabel().toLowerCase() + " seats " + o.size()
                        + " students for " + c.getCode() + " / " + o.getSection().getName());
            }
        }
        for (Faculty f : fs) {
            int load = facLoad.getOrDefault(f.getId(), 0);
            if (load > f.getMaxPerWeek()) warnings.add(f.getName() + " is assigned " + load + " periods, above the weekly limit of " + f.getMaxPerWeek());
        }
        int capacity = ps.size() * Clock.AUTO_DAYS;
        Set<Long> warned = new HashSet<>();
        for (Offering o : os) {
            int load = secLoad.get(o.getSection().getId());
            if (load > capacity && warned.add(o.getSection().getId())) {
                warnings.add(o.getSection().getName() + " needs " + load + " periods but the week only has " + capacity);
            }
        }
        List<Problem.RoomSpec> specs = rs.stream()
                .map(r -> new Problem.RoomSpec(r.getType().name(), r.getCapacity(), r.getFloor().getId().intValue())).toList();
        int[] maxPerDay = fs.stream().mapToInt(Faculty::getMaxPerDay).toArray();
        return new Input(new Problem(Clock.AUTO_DAYS, ps.size(), breaks, secIdx.size(), blocked, maxPerDay, specs, sessions), owners, rs, warnings);
    }

    private Report save(String name, String username, Input in, Solution sol, long took) {
        Timetable t = new Timetable();
        t.setName(name);
        t.setCreatedAt(LocalDateTime.now());
        t.setCreatedBy(username);
        t.setPlaced(sol.placed());
        t.setTotal(in.owners().stream().mapToInt(List::size).sum());
        t.setQuality(sol.quality());
        t.setTookMs(took);
        timetables.save(t);

        List<ScheduleEntry> list = new ArrayList<>();
        List<String> unplaced = new ArrayList<>();
        for (int i = 0; i < in.owners().size(); i++) {
            List<Offering> parts = in.owners().get(i);
            for (int k = 0; k < parts.size(); k++) {
                Offering o = parts.get(k);
                if (sol.day()[i] < 0) {
                    unplaced.add(o.getCourse().getShortName() + " for " + o.getSection().getName() + " (" + o.getFaculty().getName() + ")");
                    continue;
                }
                ScheduleEntry e = new ScheduleEntry();
                e.setTimetable(t);
                e.setOffering(o);
                e.setRoom(in.rooms().get(sol.rooms()[i][k]));
                e.setDay(sol.day()[i]);
                e.setStartPeriod(sol.period()[i]);
                e.setLength(o.getCourse().getBlockLength());
                list.add(e);
            }
        }

        entries.saveAll(list);
        audit.log("GENERATE", name + ": placed " + t.getPlaced() + "/" + t.getTotal() + ", quality " + t.getQuality());
        return new Report(t.getId(), t.getPlaced(), t.getTotal(), t.getQuality(), took, in.warnings(), unplaced);
    }
}
