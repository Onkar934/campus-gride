package com.campusgrid.security;

import com.campusgrid.model.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Data-scope rules: permissions say WHAT you may do, this class says on WHICH records. */
@Service
public class AccessService {

    public CampusUser user() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof CampusUser u) return u;
        throw new AccessDeniedException("Not signed in");
    }

    public boolean has(Permission p) {
        return user().has(p);
    }

    public boolean canSeeDrafts() {
        return has(Permission.TIMETABLE_GENERATE) || has(Permission.TIMETABLE_EDIT) || has(Permission.TIMETABLE_PUBLISH);
    }

    public void requireVisible(Timetable t) {
        if (t.getStatus() != TimetableStatus.PUBLISHED && !canSeeDrafts()) deny("This timetable is not published");
    }

    /** view is "section", "faculty" or "room". */
    public void requireView(String view, Long id) {
        if (has(Permission.TIMETABLE_VIEW_ALL)) return;
        CampusUser u = user();
        boolean own = has(Permission.TIMETABLE_VIEW_OWN)
                && (view.equals("section") && id.equals(u.getSectionId()) || view.equals("faculty") && id.equals(u.getFacultyId()));
        if (!own) deny("You can only open your own timetable");
    }

    public void requireEdit(ScheduleEntry e) {
        if (!has(Permission.TIMETABLE_EDIT)) deny("You cannot edit timetables");
        Long dept = user().getDepartmentId();
        if (dept != null && !dept.equals(e.getOffering().getSection().getDepartment().getId())) {
            deny("You can only move classes of your own department");
        }
    }

    public void requireAvailabilityEdit(Long facultyId) {
        boolean own = has(Permission.AVAILABILITY_EDIT_OWN) && facultyId.equals(user().getFacultyId());
        if (!own && !has(Permission.MASTER_MANAGE)) deny("You can only change your own availability");
    }

    private static void deny(String why) {
        throw new AccessDeniedException(why);
    }
}
