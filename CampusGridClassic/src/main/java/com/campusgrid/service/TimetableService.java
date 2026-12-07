package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.TimetableDao;
import com.campusgrid.dao.TimetableDaoImpl;
import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Period;
import com.campusgrid.model.Room;
import com.campusgrid.model.Timetable;
import com.campusgrid.model.Unavailability;
import com.campusgrid.model.Faculty;
import com.campusgrid.util.Clock;
import com.campusgrid.util.Json;
import com.campusgrid.util.NotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TimetableService {
    /** One run at a time for everything that changes a timetable. */
    static final Object LOCK = new Object();

    private final TimetableDao timetables = new TimetableDaoImpl();
    private final DataDao data = new DataDaoImpl();

    /** A free room offered for a slot. */
    public static class RoomOption {
        final long id;
        final String code;
        final int capacity;

        RoomOption(long id, String code, int capacity) {
            this.id = id;
            this.code = code;
            this.capacity = capacity;
        }
    }

    /** Whether a class may move to this slot: the free rooms if it can, the reasons if it cannot. */
    public static class SlotOption implements Json.JsonSource {
        final int day;
        final int period;
        final List<RoomOption> rooms;
        final List<String> reasons;

        SlotOption(int day, int period, List<RoomOption> rooms, List<String> reasons) {
            this.day = day;
            this.period = period;
            this.rooms = rooms;
            this.reasons = reasons;
        }

        public Map<String, Object> toJson() {
            List<Object> r = new ArrayList<Object>();
            for (RoomOption o : rooms) r.add(Json.map("id", o.id, "code", o.code, "capacity", o.capacity));
            return Json.map("day", day, "period", period, "rooms", r, "reasons", reasons);
        }
    }

    /** bundle.get(0) is the class being moved; free.get(i) are the rooms open to bundle.get(i). */
    private static class Check {
        SlotOption option;
        List<Entry> bundle;
        List<List<RoomOption>> free;
    }

    public List<Timetable> visible(LoginUser u) {
        List<Timetable> all = timetables.findAll();
        if (Access.canSeeDrafts(u)) return all;
        List<Timetable> out = new ArrayList<Timetable>();
        for (Timetable t : all) if (Timetable.PUBLISHED.equals(t.getStatus())) out.add(t);
        return out;
    }

    /** The given timetable, or the published one when id is null; null when nothing is published. */
    public Timetable resolve(LoginUser u, Long id) {
        Timetable t = id == null ? timetables.findPublished() : timetables.findById(id.longValue());
        if (id != null && t == null) throw new NotFoundException("Timetable");
        if (t != null) Access.requireVisible(u, t);
        return t;
    }

    public List<Entry> view(LoginUser u, Long timetableId, String view, long id) {
        Access.requireView(u, view, id);
        if (!view.equals("section") && !view.equals("faculty") && !view.equals("room")) throw new IllegalArgumentException("Unknown view " + view);
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : all(u, timetableId)) {
            long key = view.equals("section") ? e.getSectionId() : view.equals("faculty") ? e.getFacultyId() : e.getRoomId();
            if (key == id) out.add(e);
        }
        return out;
    }

    public List<Entry> all(LoginUser u, Long timetableId) {
        Timetable t = resolve(u, timetableId);
        return t == null ? new ArrayList<Entry>() : timetables.entries(t.getId());
    }

    public void publish(LoginUser u, long id) {
        synchronized (LOCK) {
            Timetable t = timetables.findById(id);
            if (t == null) throw new NotFoundException("Timetable");
            if (t.getPlaced() < t.getTotal()) {
                throw new IllegalArgumentException((t.getTotal() - t.getPlaced()) + " classes are not placed, so this draft cannot be published");
            }
            timetables.publish(id);
            AuditService.log(u.getUsername(), "PUBLISH", t.getName());
        }
    }

    public void delete(LoginUser u, long id) {
        synchronized (LOCK) {
            Timetable t = timetables.findById(id);
            if (t == null) throw new NotFoundException("Timetable");
            if (Timetable.PUBLISHED.equals(t.getStatus())) throw new IllegalArgumentException("Publish another timetable before deleting this one");
            timetables.delete(id);
            AuditService.log(u.getUsername(), "DELETE_TIMETABLE", t.getName());
        }
    }

    public List<SlotOption> options(LoginUser u, long entryId) {
        long ttId = timetableOf(entryId);
        List<Entry> all = timetables.entries(ttId);
        Entry e = find(all, entryId);
        Access.requireEdit(u, e);
        List<Period> ps = data.periods();
        List<Unavailability> off = data.unavailability();
        List<Room> candidates = data.rooms();
        Map<Long, Faculty> faculty = facultyById();
        List<SlotOption> out = new ArrayList<SlotOption>();
        for (int d = 0; d < Clock.DAYS.size(); d++) {
            for (int p = 0; p < ps.size(); p++) out.add(check(e, d, p, all, ps, off, candidates, faculty).option);
        }
        return out;
    }

    /**
     * Moves a class, together with the classes held in parallel with it. roomId is for the class itself; null keeps
     * its room if free. The parallel classes keep their rooms where possible.
     */
    public Entry move(LoginUser u, long entryId, int day, int period, Long roomId) {
        synchronized (LOCK) {
            Timetable t = timetables.findById(timetableOf(entryId));
            if (t == null) throw new NotFoundException("Timetable");
            if (Timetable.ARCHIVED.equals(t.getStatus())) throw new IllegalArgumentException("Archived timetables are read-only");
            List<Entry> all = timetables.entries(t.getId());
            Entry e = find(all, entryId);
            Access.requireEdit(u, e);
            if (day < 0 || day >= Clock.DAYS.size()) throw new IllegalArgumentException("Unknown day");

            Check c = check(e, day, period, all, data.periods(), data.unavailability(), data.rooms(), facultyById());
            if (!c.option.reasons.isEmpty()) throw new IllegalArgumentException(join(c.option.reasons, ". "));
            long[] chosen = assignRooms(c, roomId);
            if (chosen == null) throw new IllegalArgumentException("That room is not free or not suitable");

            Map<Long, Room> rooms = new HashMap<Long, Room>();
            for (Room r : data.rooms()) rooms.put(Long.valueOf(r.getId()), r);
            List<String> notes = new ArrayList<String>();
            for (int i = 0; i < chosen.length; i++) {
                Entry x = c.bundle.get(i);
                Room r = rooms.get(Long.valueOf(chosen[i]));
                String from = slot(x.getDay(), x.getPeriod()) + " " + x.getRoom();
                x.setDay(day);
                x.setPeriod(period);
                x.setRoomId(r.getId());
                x.setRoom(r.getCode());
                x.setPlace(r.getPlace());
                notes.add(t.getName() + ": " + x.getShortName() + " " + x.getSection() + " from " + from + " to " + slot(day, period) + " " + r.getCode());
            }
            timetables.updateEntries(c.bundle);
            for (String note : notes) AuditService.log(u.getUsername(), "MOVE_CLASS", note);
            return e;
        }
    }

    private Map<Long, Faculty> facultyById() {
        Map<Long, Faculty> map = new HashMap<Long, Faculty>();
        for (Faculty f : data.faculty()) map.put(Long.valueOf(f.getId()), f);
        return map;
    }

    /** The class and everything held in parallel with it. */
    private static List<Entry> bundleOf(Entry e, List<Entry> all) {
        List<Entry> out = new ArrayList<Entry>();
        out.add(e);
        if (e.getParallelGroup() == null) return out;
        for (Entry x : all) {
            if (x.getId() != e.getId() && x.getDay() == e.getDay() && x.getPeriod() == e.getPeriod()
                    && e.getParallelGroup().equals(x.getParallelGroup()) && x.getSectionId() == e.getSectionId()) out.add(x);
        }
        return out;
    }

    /** Same hard constraints as the solver, so a manual move can never introduce a clash. */
    private Check check(Entry e, int d, int p, List<Entry> all, List<Period> ps, List<Unavailability> off, List<Room> candidates, Map<Long, Faculty> faculty) {
        Check c = new Check();
        c.bundle = bundleOf(e, all);
        c.free = new ArrayList<List<RoomOption>>();
        int len = 1;
        for (Entry x : c.bundle) len = Math.max(len, x.getLength());
        if (p < 0 || p + len > ps.size()) {
            List<String> why = new ArrayList<String>();
            why.add("Does not fit in the day");
            c.option = new SlotOption(d, p, new ArrayList<RoomOption>(), why);
            return c;
        }
        Set<String> why = new LinkedHashSet<String>();
        for (int i = p; i < p + len - 1; i++) {
            if (ps.get(i).getBreakAfter() != null) why.add("Would run across " + ps.get(i).getBreakAfter().toLowerCase());
        }

        Set<Long> moving = new HashSet<Long>();
        for (Entry x : c.bundle) moving.add(Long.valueOf(x.getId()));
        Set<Long> busyRooms = new HashSet<Long>();
        for (Entry x : all) {
            if (moving.contains(Long.valueOf(x.getId())) || !x.overlaps(d, p, len)) continue;
            if (x.getSectionId() == e.getSectionId()) why.add(x.getSection() + " has " + x.getShortName());
            busyRooms.add(Long.valueOf(x.getRoomId()));
        }

        for (final Entry m : c.bundle) {
            Faculty f = faculty.get(Long.valueOf(m.getFacultyId()));
            for (Unavailability u : off) {
                if (u.getFacultyId() == m.getFacultyId() && u.getDay() == d && u.getPeriod() >= p && u.getPeriod() < p + len) {
                    why.add(m.getFaculty() + " is unavailable");
                    break;
                }
            }
            int load = m.getLength();
            for (Entry x : all) {
                if (moving.contains(Long.valueOf(x.getId())) || x.getDay() != d || x.getFacultyId() != m.getFacultyId()) continue;
                load += x.getLength();
                if (x.overlaps(d, p, len)) why.add(m.getFaculty() + " teaches " + x.getSection());
            }
            if (load > f.getMaxPerDay()) why.add(m.getFaculty() + " would exceed " + f.getMaxPerDay() + " periods that day");

            List<Room> fit = new ArrayList<Room>();
            for (Room r : candidates) {
                if (r.getType().equals(m.getCourseRoomType()) && r.getCapacity() >= m.getSize() && !busyRooms.contains(Long.valueOf(r.getId()))) fit.add(r);
            }
            final long own = m.getRoomId();
            Collections.sort(fit, new Comparator<Room>() {
                @Override
                public int compare(Room a, Room b) {
                    int byOwn = Boolean.compare(a.getId() != own, b.getId() != own);
                    if (byOwn != 0) return byOwn;
                    int byCapacity = Integer.compare(a.getCapacity(), b.getCapacity());
                    return byCapacity != 0 ? byCapacity : a.getCode().compareTo(b.getCode());
                }
            });
            List<RoomOption> options = new ArrayList<RoomOption>();
            for (Room r : fit) options.add(new RoomOption(r.getId(), r.getCode(), r.getCapacity()));
            c.free.add(options);
        }
        List<RoomOption> usable = new ArrayList<RoomOption>();
        for (RoomOption r : c.free.get(0)) {
            if (assignRooms(c, Long.valueOf(r.id)) != null) usable.add(r);
        }
        if (usable.isEmpty()) why.add("No suitable room is free");
        c.option = new SlotOption(d, p, usable, new ArrayList<String>(why));
        return c;
    }

    /** A different room for every class of the bundle, or null when impossible. */
    private static long[] assignRooms(Check c, Long firstRoom) {
        long[] out = new long[c.bundle.size()];
        return assignRooms(c, firstRoom, 0, out) ? out : null;
    }

    private static boolean assignRooms(Check c, Long firstRoom, int at, long[] out) {
        if (at == out.length) return true;
        for (RoomOption r : c.free.get(at)) {
            if (at == 0 && firstRoom != null && firstRoom.longValue() != r.id) continue;
            boolean used = false;
            for (int i = 0; i < at; i++) if (out[i] == r.id) used = true;
            if (used) continue;
            out[at] = r.id;
            if (assignRooms(c, firstRoom, at + 1, out)) return true;
        }
        return false;
    }

    private long timetableOf(long entryId) {
        long id = timetables.timetableOfEntry(entryId);
        if (id < 0) throw new NotFoundException("Class");
        return id;
    }

    private static Entry find(List<Entry> all, long id) {
        for (Entry x : all) if (x.getId() == id) return x;
        throw new NotFoundException("Class");
    }

    private static String slot(int d, int p) {
        return Clock.DAYS.get(d).substring(0, 3) + " P" + (p + 1);
    }

    private static String join(List<String> parts, String glue) {
        StringBuilder sb = new StringBuilder();
        for (String s : parts) {
            if (sb.length() > 0) sb.append(glue);
            sb.append(s);
        }
        return sb.toString();
    }
}
