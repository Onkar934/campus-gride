package com.campusgrid.service;

import com.campusgrid.model.Entry;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Permissions;
import com.campusgrid.model.Timetable;
import com.campusgrid.util.ForbiddenException;

/** Data-scope rules: permissions say WHAT you may do, this class says on WHICH records. */
public class Access {

    public static void require(LoginUser u, String permission) {
        if (!u.has(permission)) throw new ForbiddenException("You do not have permission for this");
    }

    public static boolean canSeeDrafts(LoginUser u) {
        return u.has(Permissions.TIMETABLE_GENERATE) || u.has(Permissions.TIMETABLE_EDIT) || u.has(Permissions.TIMETABLE_PUBLISH);
    }

    public static void requireVisible(LoginUser u, Timetable t) {
        if (!Timetable.PUBLISHED.equals(t.getStatus()) && !canSeeDrafts(u)) throw new ForbiddenException("This timetable is not published");
    }

    /** view is "section", "faculty" or "room". */
    public static void requireView(LoginUser u, String view, long id) {
        if (u.has(Permissions.TIMETABLE_VIEW_ALL)) return;
        boolean own = u.has(Permissions.TIMETABLE_VIEW_OWN)
                && (view.equals("section") && u.getSectionId() != null && id == u.getSectionId().longValue()
                || view.equals("faculty") && u.getFacultyId() != null && id == u.getFacultyId().longValue());
        if (!own) throw new ForbiddenException("You can only open your own timetable");
    }

    public static void requireEdit(LoginUser u, Entry e) {
        if (!u.has(Permissions.TIMETABLE_EDIT)) throw new ForbiddenException("You cannot edit timetables");
        Long dept = u.getDepartmentId();
        if (dept != null && dept.longValue() != e.getSectionDeptId()) {
            throw new ForbiddenException("You can only move classes of your own department");
        }
    }

    public static void requireAvailabilityEdit(LoginUser u, long facultyId) {
        boolean own = u.has(Permissions.AVAILABILITY_EDIT_OWN) && u.getFacultyId() != null && facultyId == u.getFacultyId().longValue();
        if (!own && !u.has(Permissions.MASTER_MANAGE)) throw new ForbiddenException("You can only change your own availability");
    }
}
