package com.campusgrid.solver;

import com.campusgrid.solver.Problem.Part;
import com.campusgrid.solver.Problem.RoomSpec;
import com.campusgrid.solver.Problem.Session;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Two-phase timetable solver.
 * <ol>
 *   <li><b>Construction</b> - hardest session first. When a session has no free slot it takes the cheapest
 *       occupied one and evicts the sessions in the way (an ejection chain). Frequently evicted sessions
 *       become more expensive to evict, which stops the search going round in circles.</li>
 *   <li><b>Improvement</b> - simulated annealing moves single sessions between legal slots to reduce the
 *       soft cost. Hard constraints are never broken in this phase.</li>
 * </ol>
 * A session with several parts (batches, electives) is placed as one unit, one room per part.<br>
 * Hard: no section / teacher / room clash, room type and capacity, teacher availability and daily limit,
 * blocks stay together and never cross a break.<br>
 * Soft: few gaps, same course on different days, balanced days, few floor changes, well-fitting rooms.
 */
public class TimetableSolver {
    private static final int FREE = -1;
    /** Room combinations tried per slot for a session with parallel parts. */
    private static final int MAX_COMBINATIONS = 40;

    private final Problem pb;
    private final Random rnd;
    private final int improveSteps;
    private final List<Session> sessions;
    private final int n;

    /** Occupancy grids hold the session index, or FREE. */
    private final int[][][] secOcc;
    private final int[][][] facOcc;
    private final int[][][] roomOcc;
    private final int[] day;
    private final int[] period;
    private final int[][] room;
    /** Every statically legal placement per session, packed as {day, period, room of each part}. */
    private final int[][][] candidates;
    private final int[] evictions;

    public TimetableSolver(Problem problem, long seed, int improveSteps) {
        this.pb = problem;
        this.rnd = new Random(seed);
        this.improveSteps = improveSteps;
        this.sessions = problem.sessions();
        this.n = sessions.size();
        secOcc = grid(pb.sections());
        facOcc = grid(pb.maxPerDay().length);
        roomOcc = grid(pb.rooms().size());
        day = new int[n];
        period = new int[n];
        room = new int[n][];
        evictions = new int[n];
        Arrays.fill(day, FREE);
        candidates = new int[n][][];
        for (int s = 0; s < n; s++) candidates[s] = legalPlacements(sessions.get(s));
    }

    public Solution solve() {
        construct();
        improve();
        int placed = 0;
        for (int s = 0; s < n; s++) if (day[s] != FREE) placed += sessions.get(s).parts().size();
        return new Solution(day.clone(), period.clone(), room.clone(), placed, quality());
    }

    // ---------------------------------------------------------------- phase 1: construction

    private void construct() {
        List<Integer> open = new ArrayList<>();
        for (int s = 0; s < n; s++) if (candidates[s].length > 0) open.add(s);

        int bestOpen = Integer.MAX_VALUE;
        int[] bestDay = day.clone(), bestPeriod = period.clone();
        int[][] bestRoom = room.clone();
        long limit = 60L * n + 2000;

        for (long step = 0; step < limit && !open.isEmpty(); step++) {
            int s = takeHardest(open);
            int[] target = cheapestPlacement(s);
            if (target == null) { // only the teacher's daily limit is in the way: free that teacher
                List<Part> parts = sessions.get(s).parts();
                int victim = randomSessionOfFaculty(parts.get(rnd.nextInt(parts.size())).faculty(), s);
                if (victim != FREE) {
                    unplace(victim);
                    open.add(victim);
                }
                open.add(s);
                evictions[s]++;
                continue;
            }
            for (int other : conflicts(s, target[0], target[1], roomsOf(target))) {
                unplace(other);
                evictions[other]++;
                open.add(other);
            }
            place(s, target[0], target[1], roomsOf(target));

            if (open.size() < bestOpen) {
                bestOpen = open.size();
                bestDay = day.clone();
                bestPeriod = period.clone();
                bestRoom = room.clone();
            }
        }
        if (!open.isEmpty()) { // return to the most complete state seen, not the last one
            for (int s = 0; s < n; s++) if (day[s] != FREE) unplace(s);
            for (int s = 0; s < n; s++) if (bestDay[s] != FREE) place(s, bestDay[s], bestPeriod[s], bestRoom[s]);
        }
    }

    private int takeHardest(List<Integer> open) {
        int bestAt = 0;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < open.size(); i++) {
            int s = open.get(i);
            double score = candidates[s].length / (double) (sessions.get(s).length() * (1 + evictions[s])) + rnd.nextDouble();
            if (score < best) {
                best = score;
                bestAt = i;
            }
        }
        return open.remove(bestAt);
    }

    private int[] cheapestPlacement(int s) {
        int[] best = null;
        double bestCost = Double.MAX_VALUE;
        for (int[] c : candidates[s]) {
            List<Integer> hit = conflicts(s, c[0], c[1], roomsOf(c));
            if (exceedsDailyLimit(s, c[0], hit)) continue;
            double cost = rnd.nextDouble() * 2;
            for (int other : hit) cost += 1000 + 400.0 * evictions[other];
            if (hit.isEmpty()) cost += placementCost(s, c[0], c[1], roomsOf(c));
            if (cost < bestCost) {
                bestCost = cost;
                best = c;
            }
        }
        return best;
    }

    private int randomSessionOfFaculty(int f, int except) {
        List<Integer> list = new ArrayList<>();
        for (int s = 0; s < n; s++) if (s != except && day[s] != FREE && teaches(s, f)) list.add(s);
        return list.isEmpty() ? FREE : list.get(rnd.nextInt(list.size()));
    }

    // ---------------------------------------------------------------- phase 2: improvement

    private void improve() {
        if (n == 0) return;
        double temperature = 6;
        double cooling = Math.pow(0.05 / temperature, 1.0 / Math.max(1, improveSteps));
        double current = totalCost();
        double best = current;
        int[] bestDay = day.clone(), bestPeriod = period.clone();
        int[][] bestRoom = room.clone();

        for (int i = 0; i < improveSteps; i++, temperature *= cooling) {
            int s = rnd.nextInt(n);
            if (day[s] == FREE || candidates[s].length < 2) continue;
            int[] c = candidates[s][rnd.nextInt(candidates[s].length)];
            int[] to = roomsOf(c);
            int od = day[s], op = period[s];
            int[] or = room[s];
            if (c[0] == od && c[1] == op && Arrays.equals(to, or)) continue;

            Session ses = sessions.get(s);
            double before = localCost(ses) + roomCost(s, or);
            unplace(s);
            if (!conflicts(s, c[0], c[1], to).isEmpty() || exceedsDailyLimit(s, c[0], new ArrayList<Integer>())) {
                place(s, od, op, or);
                continue;
            }
            place(s, c[0], c[1], to);
            double delta = localCost(ses) + roomCost(s, to) - before;
            if (delta <= 0 || rnd.nextDouble() < Math.exp(-delta / temperature)) {
                current += delta;
                if (current < best - 1e-9) {
                    best = current;
                    bestDay = day.clone();
                    bestPeriod = period.clone();
                    bestRoom = room.clone();
                }
            } else {
                unplace(s);
                place(s, od, op, or);
            }
        }
        for (int s = 0; s < n; s++) if (day[s] != FREE) unplace(s);
        for (int s = 0; s < n; s++) if (bestDay[s] != FREE) place(s, bestDay[s], bestPeriod[s], bestRoom[s]);
    }

    // ---------------------------------------------------------------- hard constraints

    private int[][] legalPlacements(Session s) {
        if (s.fixed() != null) return new int[][] {s.fixed()};
        List<Part> parts = s.parts();
        for (int i = 0; i < parts.size(); i++) { // one teacher in two rooms
            for (int j = i + 1; j < parts.size(); j++) {
                if (parts.get(i).faculty() == parts.get(j).faculty()) return new int[0][];
            }
        }
        List<int[]> out = new ArrayList<>();
        for (int d = 0; d < pb.days(); d++) {
            for (int p = 0; p < pb.periods(); p++) {
                if (!pb.fits(p, s.length()) || teacherBlocked(s, d, p)) continue;
                int[] packed = new int[2 + parts.size()];
                packed[0] = d;
                packed[1] = p;
                List<int[]> combos = new ArrayList<>();
                chooseRooms(parts, 0, packed, combos, parts.size() == 1 ? Integer.MAX_VALUE : MAX_COMBINATIONS);
                out.addAll(combos);
            }
        }
        return out.toArray(new int[0][]);
    }

    /** Gives each part its own room. Starts at a random room so that a capped list still varies between slots. */
    private void chooseRooms(List<Part> parts, int at, int[] packed, List<int[]> out, int limit) {
        if (at == parts.size()) {
            out.add(packed.clone());
            return;
        }
        int size = pb.rooms().size();
        int offset = size == 0 ? 0 : rnd.nextInt(size);
        for (int i = 0; i < size && out.size() < limit; i++) {
            int r = (i + offset) % size;
            RoomSpec spec = pb.rooms().get(r);
            if (!spec.type().equals(parts.get(at).roomType()) || spec.capacity() < parts.get(at).strength()) continue;
            boolean used = false;
            for (int q = 0; q < at; q++) used |= packed[2 + q] == r;
            if (used) continue;
            packed[2 + at] = r;
            chooseRooms(parts, at + 1, packed, out, limit);
        }
    }

    private static int[] roomsOf(int[] packed) {
        return Arrays.copyOfRange(packed, 2, packed.length);
    }

    private boolean teaches(int s, int f) {
        for (Part p : sessions.get(s).parts()) if (p.faculty() == f) return true;
        return false;
    }

    private boolean teacherBlocked(Session s, int d, int p) {
        for (Part part : s.parts()) {
            if (s.length() > pb.maxPerDay()[part.faculty()]) return true;
            for (int i = p; i < p + s.length(); i++) if (pb.blocked()[part.faculty()][d][i]) return true;
        }
        return false;
    }

    private List<Integer> conflicts(int s, int d, int p, int[] rooms) {
        Session ses = sessions.get(s);
        List<Integer> hit = new ArrayList<>(2);
        for (int i = p; i < p + ses.length(); i++) {
            addConflict(hit, secOcc[ses.section()][d][i], s);
            for (int k = 0; k < rooms.length; k++) {
                addConflict(hit, facOcc[ses.parts().get(k).faculty()][d][i], s);
                addConflict(hit, roomOcc[rooms[k]][d][i], s);
            }
        }
        return hit;
    }

    private static void addConflict(List<Integer> hit, int occupant, int self) {
        if (occupant != FREE && occupant != self && !hit.contains(occupant)) hit.add(occupant);
    }

    private boolean exceedsDailyLimit(int s, int d, List<Integer> leaving) {
        Session ses = sessions.get(s);
        if (ses.fixed() != null) return false;
        for (Part part : ses.parts()) {
            int load = ses.length();
            for (int occ : facOcc[part.faculty()][d]) if (occ != FREE && occ != s && !leaving.contains(occ)) load++;
            if (load > pb.maxPerDay()[part.faculty()]) return true;
        }
        return false;
    }

    private void place(int s, int d, int p, int[] rooms) {
        day[s] = d;
        period[s] = p;
        room[s] = rooms;
        mark(s, s);
    }

    private void unplace(int s) {
        mark(s, FREE);
        day[s] = FREE;
    }

    private void mark(int s, int value) {
        Session ses = sessions.get(s);
        for (int i = period[s]; i < period[s] + ses.length(); i++) {
            secOcc[ses.section()][day[s]][i] = value;
            for (int k = 0; k < room[s].length; k++) {
                facOcc[ses.parts().get(k).faculty()][day[s]][i] = value;
                roomOcc[room[s][k]][day[s]][i] = value;
            }
        }
    }

    // ---------------------------------------------------------------- soft constraints

    private double placementCost(int s, int d, int p, int[] r) {
        double before = localCost(sessions.get(s));
        place(s, d, p, r);
        double cost = localCost(sessions.get(s)) - before + roomCost(s, r);
        unplace(s);
        return cost;
    }

    private double localCost(Session s) {
        double cost = sectionCost(s.section());
        for (Part p : s.parts()) cost += facultyCost(p.faculty());
        return cost;
    }

    private double sectionCost(int sec) {
        double cost = 0;
        for (int d = 0; d < pb.days(); d++) {
            int[] row = secOcc[sec][d];
            int load = load(row);
            cost += 3 * gaps(row, load);
            if (load > 6) cost += 4;
            if (load == 1) cost += 3;
            int previous = FREE;
            for (int p = 0; p < pb.periods(); p++) {
                int s = row[p];
                if (s == FREE) {
                    previous = FREE;
                    continue;
                }
                if (s == previous) continue;
                if (previous != FREE && pb.rooms().get(room[s][0]).floor() != pb.rooms().get(room[previous][0]).floor()) cost += 0.5;
                for (int q = 0; q < p; q++) { // same course twice in one day
                    int t = row[q];
                    if (t != FREE && t != s && sessions.get(t).course() == sessions.get(s).course()) cost += 6;
                }
                previous = s;
            }
        }
        return cost;
    }

    private double facultyCost(int f) {
        double cost = 0;
        for (int d = 0; d < pb.days(); d++) {
            int[] row = facOcc[f][d];
            cost += gaps(row, load(row));
            int run = 0;
            for (int s : row) {
                run = s == FREE ? 0 : run + 1;
                if (run == 4) cost += 3;
            }
        }
        return cost;
    }

    private double roomCost(int s, int[] r) {
        double cost = 0;
        for (int i = 0; i < r.length; i++) cost += Math.max(0, pb.rooms().get(r[i]).capacity() - sessions.get(s).parts().get(i).strength()) / 60.0;
        return cost;
    }

    private double totalCost() {
        double c = 0;
        for (int i = 0; i < secOcc.length; i++) c += sectionCost(i);
        for (int i = 0; i < facOcc.length; i++) c += facultyCost(i);
        for (int s = 0; s < n; s++) if (day[s] != FREE) c += roomCost(s, room[s]);
        return c;
    }

    /** 100 = every preference met; loses one point per 1% of "one gap per class" worth of cost. */
    private int quality() {
        if (n == 0) return 100;
        return (int) Math.round(Math.max(0, 100 - 100 * totalCost() / (3.0 * n)));
    }

    private static int load(int[] row) {
        int c = 0;
        for (int v : row) if (v != FREE) c++;
        return c;
    }

    private static int gaps(int[] row, int load) {
        if (load < 2) return 0;
        int first = 0, last = row.length - 1;
        while (row[first] == FREE) first++;
        while (row[last] == FREE) last--;
        return last - first + 1 - load;
    }

    private int[][][] grid(int size) {
        int[][][] g = new int[size][pb.days()][pb.periods()];
        for (int[][] a : g) for (int[] b : a) Arrays.fill(b, FREE);
        return g;
    }
}
