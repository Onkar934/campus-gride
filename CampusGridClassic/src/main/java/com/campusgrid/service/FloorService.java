package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.MasterDao;
import com.campusgrid.dao.MasterDaoImpl;
import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Room;
import com.campusgrid.model.RoomTypes;
import com.campusgrid.util.Json;
import com.campusgrid.util.NotFoundException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FloorService {
    public static final int CANVAS_W = 1000;
    public static final int CANVAS_H = 560;
    private static final int MIN_SIZE = 30;

    private final DataDao data = new DataDaoImpl();
    private final MasterDao master = new MasterDaoImpl();
    private final TimetableService timetables = new TimetableService();

    /** For the page: id, building, name and level of each floor. */
    public List<Map<String, Object>> floors() {
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (String[] f : data.floors()) out.add(Json.map("id", f[0], "building", f[1], "name", f[2], "level", f[3]));
        return out;
    }

    public List<Room> rooms(long floorId) {
        List<Room> out = new ArrayList<Room>();
        for (Room r : data.rooms()) if (r.getFloorId() == floorId) out.add(r);
        return out;
    }

    /** Teaching rooms with no class in the given slot. */
    public List<Room> free(LoginUser u, Long timetableId, int day, int period, int capacity, String type) {
        Set<Long> busy = new HashSet<Long>();
        for (Entry e : timetables.all(u, timetableId)) {
            if (e.getDay() == day && period >= e.getPeriod() && period < e.getPeriod() + e.getLength()) busy.add(Long.valueOf(e.getRoomId()));
        }
        List<Room> out = new ArrayList<Room>();
        for (Room r : data.rooms()) {
            if (r.isTeaching() && r.getCapacity() >= capacity && (type == null || type.equals(r.getType())) && !busy.contains(Long.valueOf(r.getId()))) out.add(r);
        }
        return out;
    }

    /** Every class held in one room. */
    public List<Entry> roomSchedule(LoginUser u, Long timetableId, long roomId) {
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : timetables.all(u, timetableId)) if (e.getRoomId() == roomId) out.add(e);
        return out;
    }

    /** boxes: {room id, x, y, width, height}. */
    public void saveLayout(LoginUser u, long floorId, List<long[]> boxes) {
        Set<Long> onFloor = new HashSet<Long>();
        for (Room r : rooms(floorId)) onFloor.add(Long.valueOf(r.getId()));
        List<long[]> clean = new ArrayList<long[]>();
        for (long[] b : boxes) {
            if (!onFloor.contains(Long.valueOf(b[0]))) throw new IllegalArgumentException("A room does not belong to this floor");
            long w = clamp(b[3], MIN_SIZE, CANVAS_W);
            long h = clamp(b[4], MIN_SIZE, CANVAS_H);
            clean.add(new long[] {b[0], clamp(b[1], 0, CANVAS_W - w), clamp(b[2], 0, CANVAS_H - h), w, h});
        }
        data.saveBoxes(clean);
        AuditService.log(u.getUsername(), "FLOOR_LAYOUT", "Saved layout of " + boxes.size() + " rooms on floor " + floorId);
    }

    public Room addRoom(LoginUser u, long floorId, String code, String name, String type, int capacity) {
        if (code == null || code.trim().isEmpty() || type == null || !RoomTypes.exists(type)) throw new IllegalArgumentException("Code and type are required");
        if (code.length() > 20 || name != null && name.length() > 60) throw new IllegalArgumentException("Code or name is too long");
        if (capacity < 0) throw new IllegalArgumentException("Capacity cannot be negative");
        boolean known = false;
        for (String[] f : data.floors()) if (Long.parseLong(f[0]) == floorId) known = true;
        if (!known) throw new NotFoundException("Floor");
        String c = code.trim();
        String n = name == null || name.trim().isEmpty() ? c : name.trim();
        long id = data.insertRoom(c, n, type, capacity, floorId, 420, 220, 160, 120);
        AuditService.log(u.getUsername(), "ADD_ROOM", c);
        return data.room(id);
    }

    public void deleteRoom(LoginUser u, long id) {
        Room r = data.room(id);
        if (r == null) throw new NotFoundException("Room");
        master.delete("rooms", id);
        AuditService.log(u.getUsername(), "DELETE_ROOM", r.getCode());
    }

    private static long clamp(long v, long lo, long hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
