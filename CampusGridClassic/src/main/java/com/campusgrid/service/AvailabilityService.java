package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.model.Faculty;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Unavailability;
import com.campusgrid.util.Clock;
import com.campusgrid.util.Json;
import com.campusgrid.util.NotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AvailabilityService {
    private final DataDao data = new DataDaoImpl();

    /** The blocked slots of a teacher as {day, period} objects. */
    public List<Map<String, Object>> get(LoginUser u, long facultyId) {
        Access.requireAvailabilityEdit(u, facultyId);
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Unavailability x : data.unavailabilityOf(facultyId)) out.add(Json.map("day", x.getDay(), "period", x.getPeriod()));
        return out;
    }

    /** slots look like "2-5" (day 2, period 5). */
    public void set(LoginUser u, long facultyId, String[] slots) {
        Access.requireAvailabilityEdit(u, facultyId);
        Faculty f = null;
        for (Faculty x : data.faculty()) if (x.getId() == facultyId) f = x;
        if (f == null) throw new NotFoundException("Faculty");
        int periodCount = data.periods().size();
        Set<String> unique = new LinkedHashSet<String>();
        for (String s : slots) unique.add(s);
        List<Unavailability> list = new ArrayList<Unavailability>();
        for (String s : unique) {
            String[] parts = s.split("-");
            try {
                int d = Integer.parseInt(parts[0]);
                int p = Integer.parseInt(parts[1]);
                if (d < 0 || d >= Clock.DAYS.size() || p < 0 || p >= periodCount) throw new IllegalArgumentException("Unknown slot");
                list.add(new Unavailability(facultyId, d, p));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Unknown slot");
            }
        }
        data.replaceUnavailability(facultyId, list);
        AuditService.log(u.getUsername(), "AVAILABILITY", f.getName() + ": " + slots.length + " blocked periods");
    }
}
