package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import com.campusgrid.security.AccessService;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TimetableService {
    private final TimetableRepository timetables;
    private final ScheduleEntryRepository entries;
    private final RoomRepository rooms;
    private final PeriodRepository periods;
    private final UnavailabilityRepository unavailability;
    private final AccessService access;
    private final AuditService audit;

    public record RoomOption(Long id, String code, int capacity) {}

    /** Whether a class may move to this slot: the free rooms if it can, the reasons if it cannot. */
    public record SlotOption(int day, int period, List<RoomOption> rooms, List<String> reasons) {}

    @Transactional(readOnly = true)
    public List<Timetable> visible() {
        List<Timetable> all = timetables.findAllByOrderByIdDesc();
        return access.canSeeDrafts() ? all : all.stream().filter(t -> t.getStatus() == TimetableStatus.PUBLISHED).toList();
    }

    /** The given timetable, or the published one when id is null; empty when nothing is published. */
    @Transactional(readOnly = true)
    public Optional<Timetable> resolve(Long id) {
        Optional<Timetable> t = id == null ? timetables.findFirstByStatusOrderByIdDesc(TimetableStatus.PUBLISHED) : timetables.findById(id);
        if (id != null && t.isEmpty()) throw new NotFoundException("Timetable");
        t.ifPresent(access::requireVisible);
        return t;
    }

    @Transactional(readOnly = true)
    public List<EntryView> view(Long timetableId, String view, Long id) {
        access.requireView(view, id);
        return resolve(timetableId).map(t -> entries.findFull(t.getId()).stream().map(EntryView::of).filter(e -> switch (view) {
            case "section" -> e.sectionId().equals(id);
            case "faculty" -> e.facultyId().equals(id);
            case "room" -> e.roomId().equals(id);
            default -> throw new IllegalArgumentException("Unknown view " + view);
        }).toList()).orElse(List.of());
    }

    @Transactional(readOnly = true)
    public List<EntryView> all(Long timetableId) {
        return resolve(timetableId).map(t -> entries.findFull(t.getId()).stream().map(EntryView::of).toList()).orElse(List.of());
    }

    public void publish(Long id) {
        Timetable t = timetables.lockById(id).orElseThrow(() -> new NotFoundException("Timetable"));
        if (t.getPlaced() < t.getTotal()) {
            throw new IllegalArgumentException((t.getTotal() - t.getPlaced()) + " classes are not placed, so this draft cannot be published");
        }
        timetables.findByStatus(TimetableStatus.PUBLISHED).forEach(p -> p.setStatus(TimetableStatus.ARCHIVED));
        t.setStatus(TimetableStatus.PUBLISHED);
        audit.log("PUBLISH", t.getName());
    }

    public void delete(Long id) {
        Timetable t = timetables.lockById(id).orElseThrow(() -> new NotFoundException("Timetable"));
        if (t.getStatus() == TimetableStatus.PUBLISHED) throw new IllegalArgumentException("Publish another timetable before deleting this one");
        entries.deleteForTimetable(id);
        timetables.delete(t);
        audit.log("DELETE_TIMETABLE", t.getName());
    }

    @Transactional(readOnly = true)
    public List<SlotOption> options(Long entryId) {
        Long ttId = timetableOf(entryId);
        List<ScheduleEntry> all = entries.findFull(ttId);
        ScheduleEntry e = find(all, entryId);
        access.requireEdit(e);
        List<Period> ps = periods.findAllByOrderByOrdinalNo();
        List<Unavailability> off = unavailability.findAll();
        List<Room> candidates = rooms.findAllFull();
        List<SlotOption> out = new ArrayList<>();
        for (int d = 0; d < Clock.DAYS.size(); d++) {
            for (int p = 0; p < ps.size(); p++) out.add(check(e, d, p, all, ps, off, candidates).option());
        }
        return out;
    }

    /**
     * Moves a class, together with the classes held in parallel with it. roomId is for the class itself; null keeps
     * its room if free. The parallel classes keep their rooms where possible.
     */
    public EntryView move(Long entryId, int day, int period, Long roomId) {
        Timetable t = timetables.lockById(timetableOf(entryId)).orElseThrow(() -> new NotFoundException("Timetable"));
        if (t.getStatus() == TimetableStatus.ARCHIVED) throw new IllegalArgumentException("Archived timetables are read-only");
        List<ScheduleEntry> all = entries.findFull(t.getId());
        ScheduleEntry e = find(all, entryId);
        access.requireEdit(e);
        if (day < 0 || day >= Clock.DAYS.size()) throw new IllegalArgumentException("Unknown day");

        Check c = check(e, day, period, all, periods.findAllByOrderByOrdinalNo(), unavailability.findAll(), rooms.findAllFull());
        if (!c.option().reasons().isEmpty()) throw new IllegalArgumentException(String.join(". ", c.option().reasons()));
        Long[] chosen = assignRooms(c, roomId);
        if (chosen == null) throw new IllegalArgumentException("That room is not free or not suitable");

        for (int i = 0; i < chosen.length; i++) {
            ScheduleEntry x = c.bundle().get(i);
            String from = slot(x.getDay(), x.getStartPeriod()) + " " + x.getRoom().getCode();
            x.setDay(day);
            x.setStartPeriod(period);
            x.setRoom(rooms.findById(chosen[i]).orElseThrow());
            audit.log("MOVE_CLASS", t.getName() + ": " + x.getOffering().getCourse().getShortName() + " " + x.getOffering().getSection().getName()
                    + " from " + from + " to " + slot(day, period) + " " + x.getRoom().getCode());
        }
        return EntryView.of(e);
    }

    /** bundle.get(0) is the class being moved; free.get(i) are the rooms open to bundle.get(i). */
    private record Check(SlotOption option, List<ScheduleEntry> bundle, List<List<RoomOption>> free) {}

    /** The class and everything held in parallel with it. */
    private static List<ScheduleEntry> bundleOf(ScheduleEntry e, List<ScheduleEntry> all) {
        List<ScheduleEntry> out = new ArrayList<>(List.of(e));
        Offering o = e.getOffering();
        if (o.getParallelGroup() == null) return out;
        for (ScheduleEntry x : all) {
            if (!x.getId().equals(e.getId()) && x.getDay() == e.getDay() && x.getStartPeriod() == e.getStartPeriod()
                    && o.getParallelGroup().equals(x.getOffering().getParallelGroup())
                    && x.getOffering().getSection().getId().equals(o.getSection().getId())) out.add(x);
        }
        return out;
    }

    /** Same hard constraints as the solver, so a manual move can never introduce a clash. */
    private Check check(ScheduleEntry e, int d, int p, List<ScheduleEntry> all, List<Period> ps, List<Unavailability> off, List<Room> candidates) {
        List<ScheduleEntry> bundle = bundleOf(e, all);
        int len = bundle.stream().mapToInt(ScheduleEntry::getLength).max().orElse(1);
        if (p < 0 || p + len > ps.size()) return new Check(new SlotOption(d, p, List.of(), List.of("Does not fit in the day")), bundle, List.of());
        Set<String> why = new LinkedHashSet<>();
        for (int i = p; i < p + len - 1; i++) if (ps.get(i).getBreakAfter() != null) why.add("Would run across " + ps.get(i).getBreakAfter().toLowerCase());

        Set<Long> moving = new HashSet<>();
        bundle.forEach(x -> moving.add(x.getId()));
        Set<Long> busyRooms = new HashSet<>();
        for (ScheduleEntry x : all) {
            if (moving.contains(x.getId()) || !x.overlaps(d, p, len)) continue;
            if (x.getOffering().getSection().getId().equals(e.getOffering().getSection().getId())) {
                why.add(x.getOffering().getSection().getName() + " has " + x.getOffering().getCourse().getShortName());
            }
            busyRooms.add(x.getRoom().getId());
        }

        List<List<RoomOption>> free = new ArrayList<>();
        for (ScheduleEntry m : bundle) {
            Offering o = m.getOffering();
            Faculty f = o.getFaculty();
            if (off.stream().anyMatch(u -> u.getFaculty().getId().equals(f.getId()) && u.getDay() == d && u.getPeriod() >= p && u.getPeriod() < p + len)) {
                why.add(f.getName() + " is unavailable");
            }
            int load = m.getLength();
            for (ScheduleEntry x : all) {
                if (moving.contains(x.getId()) || x.getDay() != d || !x.getOffering().getFaculty().getId().equals(f.getId())) continue;
                load += x.getLength();
                if (x.overlaps(d, p, len)) why.add(f.getName() + " teaches " + x.getOffering().getSection().getName());
            }
            if (load > f.getMaxPerDay()) why.add(f.getName() + " would exceed " + f.getMaxPerDay() + " periods that day");
            free.add(candidates.stream()
                    .filter(r -> r.getType() == o.getCourse().getRoomType() && r.getCapacity() >= o.size() && !busyRooms.contains(r.getId()))
                    .sorted(Comparator.comparing((Room r) -> !r.getId().equals(m.getRoom().getId())).thenComparingInt(Room::getCapacity).thenComparing(Room::getCode))
                    .map(r -> new RoomOption(r.getId(), r.getCode(), r.getCapacity())).toList());
        }
        Check c = new Check(null, bundle, free);
        List<RoomOption> usable = free.get(0).stream().filter(r -> assignRooms(c, r.id()) != null).toList();
        if (usable.isEmpty()) why.add("No suitable room is free");
        return new Check(new SlotOption(d, p, usable, List.copyOf(why)), bundle, free);
    }

    /** A different room for every class of the bundle, or null when impossible. */
    private static Long[] assignRooms(Check c, Long firstRoom) {
        Long[] out = new Long[c.bundle().size()];
        return assignRooms(c, firstRoom, 0, out) ? out : null;
    }

    private static boolean assignRooms(Check c, Long firstRoom, int at, Long[] out) {
        if (at == out.length) return true;
        for (RoomOption r : c.free().get(at)) {
            if (at == 0 && firstRoom != null && !firstRoom.equals(r.id()) || Arrays.asList(out).subList(0, at).contains(r.id())) continue;
            out[at] = r.id();
            if (assignRooms(c, firstRoom, at + 1, out)) return true;
        }
        return false;
    }

    private Long timetableOf(Long entryId) {
        Long id = entries.timetableIdOf(entryId);
        if (id == null) throw new NotFoundException("Class");
        return id;
    }

    private static ScheduleEntry find(List<ScheduleEntry> all, Long id) {
        return all.stream().filter(x -> x.getId().equals(id)).findFirst().orElseThrow(() -> new NotFoundException("Class"));
    }

    private static String slot(int d, int p) {
        return Clock.DAYS.get(d).substring(0, 3) + " P" + (p + 1);
    }
}
