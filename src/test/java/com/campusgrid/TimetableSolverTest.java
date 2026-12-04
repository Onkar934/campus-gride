package com.campusgrid;

import static org.junit.jupiter.api.Assertions.*;

import com.campusgrid.scheduler.*;
import com.campusgrid.scheduler.Problem.RoomSpec;
import com.campusgrid.scheduler.Problem.Session;
import java.util.*;
import org.junit.jupiter.api.Test;

class TimetableSolverTest {
    private static final boolean[] BREAKS = {false, true, false, true, false, false, false};

    @Test
    void placesEverythingWithoutBreakingAnyHardRule() {
        for (long seed = 1; seed <= 5; seed++) {
            Problem p = bigProblem();
            Solution s = new TimetableSolver(p, seed, 5000).solve();
            assertEquals(p.sessions().size(), s.placed());
            assertHardRules(p, s);
        }
    }

    @Test
    void solvesATightWeekWithNoSpareSlot() {
        // one section, one teacher, one room, 35 classes for 35 slots
        List<Session> list = new ArrayList<>();
        for (int i = 0; i < 35; i++) list.add(new Session(i, 0, 0, 40, "LECTURE", 1));
        Problem p = new Problem(5, 7, BREAKS, 1, new boolean[1][5][7], new int[] {7}, List.of(new RoomSpec("LECTURE", 40, 0)), list);
        Solution s = new TimetableSolver(p, 1, 1000).solve();
        assertEquals(35, s.placed());
        assertHardRules(p, s);
    }

    @Test
    void leavesImpossibleClassesUnplacedInsteadOfCreatingAClash() {
        List<Session> list = new ArrayList<>();
        for (int i = 0; i < 40; i++) list.add(new Session(i, 0, 0, 40, "LECTURE", 1));
        list.add(new Session(99, 0, 0, 500, "LECTURE", 1)); // no room is that big
        Problem p = new Problem(5, 7, BREAKS, 1, new boolean[1][5][7], new int[] {7}, List.of(new RoomSpec("LECTURE", 40, 0)), list);
        Solution s = new TimetableSolver(p, 1, 1000).solve();
        assertEquals(35, s.placed());
        assertEquals(-1, s.day()[40]);
        assertHardRules(p, s);
    }

    @Test
    void respectsDailyLimitAndAvailability() {
        List<Session> list = new ArrayList<>();
        for (int i = 0; i < 8; i++) list.add(new Session(i, i % 2, 0, 30, "LECTURE", 1));
        boolean[][][] blocked = new boolean[1][5][7];
        for (int p = 0; p < 7; p++) blocked[0][0][p] = true; // off on Monday, 2 a day on the other four
        Problem p = new Problem(5, 7, BREAKS, 2, blocked, new int[] {2}, List.of(new RoomSpec("LECTURE", 40, 0)), list);
        Solution s = new TimetableSolver(p, 3, 1000).solve();
        assertEquals(8, s.placed());
        assertHardRules(p, s);
    }

    @Test
    void parallelPartsShareTheTimeButNotTeacherOrRoom() {
        List<Session> list = new ArrayList<>();
        for (int sec = 0; sec < 3; sec++) {
            for (int i = 0; i < 4; i++) {
                list.add(new Session(i, sec, List.of(new Problem.Part(0, 30, "LAB"), new Problem.Part(1 + sec, 30, "LAB")), 2, null));
            }
        }
        list.add(new Session(50, 0, List.of(new Problem.Part(4, 30, "LAB")), 2, new int[] {2, 4, 1})); // pinned
        Problem p = new Problem(5, 7, BREAKS, 3, new boolean[5][5][7], new int[] {6, 6, 6, 6, 6},
                List.of(new RoomSpec("LAB", 30, 0), new RoomSpec("LAB", 35, 0), new RoomSpec("LAB", 20, 0)), list);
        Solution s = new TimetableSolver(p, 5, 3000).solve();
        assertEquals(25, s.placed());
        assertArrayEquals(new int[] {2, 4, 1}, new int[] {s.day()[12], s.period()[12], s.rooms()[12][0]});
        assertHardRules(p, s);
    }

    @Test
    void oneTeacherCannotTakeTwoParallelParts() {
        Session bad = new Session(1, 0, List.of(new Problem.Part(0, 20, "LAB"), new Problem.Part(0, 20, "LAB")), 1, null);
        Problem p = new Problem(5, 7, BREAKS, 1, new boolean[1][5][7], new int[] {6}, List.of(new RoomSpec("LAB", 30, 0), new RoomSpec("LAB", 30, 0)), List.of(bad));
        assertEquals(0, new TimetableSolver(p, 1, 100).solve().placed());
    }

    private static Problem bigProblem() {
        Random r = new Random(7);
        List<Session> list = new ArrayList<>();
        for (int sec = 0; sec < 8; sec++) {
            for (int c = 0; c < 5; c++) for (int k = 0; k < 4; k++) list.add(new Session(c, sec, c * 2 + sec % 2 + (sec / 4) * 10, 50, "LECTURE", 1));
            for (int l = 0; l < 2; l++) list.add(new Session(10 + l, sec, l * 2 + sec % 2 + (sec / 4) * 10, 50, "LAB", 2));
        }
        boolean[][][] blocked = new boolean[20][5][7];
        for (int i = 0; i < 30; i++) blocked[r.nextInt(20)][r.nextInt(5)][r.nextInt(7)] = true;
        int[] max = new int[20];
        Arrays.fill(max, 5);
        List<RoomSpec> rooms = new ArrayList<>();
        for (int i = 0; i < 7; i++) rooms.add(new RoomSpec("LECTURE", 50 + i * 5, i / 3));
        for (int i = 0; i < 3; i++) rooms.add(new RoomSpec("LAB", 60, i));
        return new Problem(5, 7, BREAKS, 8, blocked, max, rooms, list);
    }

    private static void assertHardRules(Problem p, Solution s) {
        Set<String> taken = new HashSet<>();
        Map<String, Integer> load = new HashMap<>();
        for (int i = 0; i < p.sessions().size(); i++) {
            if (s.day()[i] < 0) continue;
            Session x = p.sessions().get(i);
            for (int k = 0; k < x.parts().size(); k++) {
                RoomSpec room = p.rooms().get(s.rooms()[i][k]);
                assertEquals(x.parts().get(k).roomType(), room.type());
                assertTrue(room.capacity() >= x.parts().get(k).strength(), "room too small");
                for (int q = s.period()[i]; q < s.period()[i] + x.length(); q++) {
                    String at = s.day()[i] + "/" + q;
                    int f = x.parts().get(k).faculty();
                    assertTrue(taken.add("faculty" + f + "@" + at), "teacher clash");
                    assertTrue(taken.add("room" + s.rooms()[i][k] + "@" + at), "room clash");
                    assertFalse(p.blocked()[f][s.day()[i]][q], "teacher unavailable");
                }
                load.merge(x.parts().get(k).faculty() + "@" + s.day()[i], x.length(), Integer::sum);
            }
            assertTrue(p.fits(s.period()[i], x.length()), "block crosses a break");
            for (int q = s.period()[i]; q < s.period()[i] + x.length(); q++) {
                String at = s.day()[i] + "/" + q;
                assertTrue(taken.add("section" + x.section() + "@" + at), "section clash");
             }
        }
        load.forEach((k, v) -> assertTrue(v <= p.maxPerDay()[Integer.parseInt(k.split("@")[0])], "daily limit"));
    }
}
