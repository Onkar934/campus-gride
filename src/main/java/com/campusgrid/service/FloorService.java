package com.campusgrid.service;

import com.campusgrid.model.*;
import com.campusgrid.repo.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class FloorService {
    public static final int CANVAS_W = 1000;
    public static final int CANVAS_H = 560;
    private static final int MIN_SIZE = 30;

    private final FloorRepository floors;
    private final RoomRepository rooms;
    private final TimetableService timetables;
    private final AuditService audit;

    public record FloorView(Long id, String building, String name, int level) {}
    public record RoomView(Long id, String code, String name, String type, String typeLabel, boolean teaching, int capacity,
                           int x, int y, int w, int h, Long floorId, String place) {}
    public record Box(Long id, int x, int y, int w, int h) {}
    public record NewRoom(String code, String name, RoomType type, int capacity) {}

    @Transactional(readOnly = true)
    public List<FloorView> floors() {
        return floors.findAllOrdered().stream().map(f -> new FloorView(f.getId(), f.getBuilding().getName(), f.getName(), f.getLevel())).toList();
    }

    @Transactional(readOnly = true)
    public List<RoomView> rooms(Long floorId) {
        return rooms.findAllFull().stream().filter(r -> r.getFloor().getId().equals(floorId)).map(FloorService::view).toList();
    }

    /** Teaching rooms with no class in the given slot. */
    @Transactional(readOnly = true)
    public List<RoomView> free(Long timetableId, int day, int period, int capacity, RoomType type) {
        Set<Long> busy = new HashSet<>();
        for (EntryView e : timetables.all(timetableId)) {
            if (e.day() == day && period >= e.period() && period < e.period() + e.length()) busy.add(e.roomId());
        }
        return rooms.findAllFull().stream()
                .filter(r -> r.getType().isTeaching() && r.getCapacity() >= capacity && (type == null || r.getType() == type) && !busy.contains(r.getId()))
                .map(FloorService::view).toList();
    }

    public void saveLayout(Long floorId, List<Box> boxes) {
        Map<Long, Room> byId = new HashMap<>();
        rooms.findByFloor_IdOrderByCode(floorId).forEach(r -> byId.put(r.getId(), r));
        for (Box b : boxes) {
            Room r = byId.get(b.id());
            if (r == null) throw new IllegalArgumentException("A room does not belong to this floor");
            int w = clamp(b.w(), MIN_SIZE, CANVAS_W);
            int h = clamp(b.h(), MIN_SIZE, CANVAS_H);
            r.setWidth(w);
            r.setHeight(h);
            r.setPosX(clamp(b.x(), 0, CANVAS_W - w));
            r.setPosY(clamp(b.y(), 0, CANVAS_H - h));
        }
        audit.log("FLOOR_LAYOUT", "Saved layout of " + boxes.size() + " rooms on floor " + floorId);
    }

    public RoomView addRoom(Long floorId, NewRoom n) {
        if (n.code() == null || n.code().isBlank() || n.type() == null) throw new IllegalArgumentException("Code and type are required");
        if (n.code().length() > 20 || n.name() != null && n.name().length() > 60) throw new IllegalArgumentException("Code or name is too long");
        if (n.capacity() < 0) throw new IllegalArgumentException("Capacity cannot be negative");
        Room r = new Room();
        r.setCode(n.code().trim());
        r.setName(n.name() == null || n.name().isBlank() ? r.getCode() : n.name().trim());
        r.setType(n.type());
        r.setCapacity(n.capacity());
        r.setFloor(floors.findById(floorId).orElseThrow(() -> new NotFoundException("Floor")));
        r.setPosX(420);
        r.setPosY(220);
        r.setWidth(160);
        r.setHeight(120);
        rooms.saveAndFlush(r);
        audit.log("ADD_ROOM", r.getCode());
        return view(r);
    }

    public void deleteRoom(Long id) {
        Room r = rooms.findById(id).orElseThrow(() -> new NotFoundException("Room"));
        rooms.delete(r);
        rooms.flush();
        audit.log("DELETE_ROOM", r.getCode());
    }

    private static RoomView view(Room r) {
        return new RoomView(r.getId(), r.getCode(), r.getName(), r.getType().name(), r.getType().getLabel(), r.getType().isTeaching(),
                r.getCapacity(), r.getPosX(), r.getPosY(), r.getWidth(), r.getHeight(), r.getFloor().getId(),
                r.getFloor().getBuilding().getName() + ", " + r.getFloor().getName());
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
