package com.campusgrid.service;

import com.campusgrid.dao.DataDao;
import com.campusgrid.dao.DataDaoImpl;
import com.campusgrid.dao.MasterDao;
import com.campusgrid.dao.MasterDaoImpl;
import com.campusgrid.dao.RoleDao;
import com.campusgrid.dao.RoleDaoImpl;
import com.campusgrid.dao.UserDao;
import com.campusgrid.dao.UserDaoImpl;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Permissions;
import com.campusgrid.model.Role;
import com.campusgrid.model.User;
import com.campusgrid.util.ForbiddenException;
import com.campusgrid.util.NotFoundException;
import com.campusgrid.util.Passwords;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UserService {
    private static final String ADMIN = "ADMIN";

    private final UserDao users = new UserDaoImpl();
    private final RoleDao roles = new RoleDaoImpl();
    private final MasterDao master = new MasterDaoImpl();

    /** What the user form sends. password is optional on update and required on create. */
    public static class UserForm {
        public String username;
        public String fullName;
        public String password;
        public boolean enabled;
        public Long role;
        public Long department;
        public Long faculty;
        public Long section;
    }

    /**
     * Teachers may sign in with their name as shown in the timetable: "Stuti Ahuja" or "Prof. Stuti Ahuja"
     * finds the account "stuti.ahuja".
     */
    public static String loginName(String typed) {
        if (typed == null) return "";
        String s = typed.trim().toLowerCase(Locale.ROOT).replaceFirst("^(dr|prof|mr|mrs|ms)\\.?\\s+", "");
        return s.replaceAll("\\s+", ".");
    }

    public List<User> list() {
        return users.findAll();
    }

    public void save(LoginUser actor, Long id, UserForm f) {
        User u = id == null ? new User() : users.findById(id.longValue());
        if (u == null) throw new NotFoundException("User");
        if (f.role == null) throw new IllegalArgumentException("Choose a role");
        Role role = roles.findById(f.role.longValue());
        if (role == null) throw new IllegalArgumentException("Unknown role");
        // Stops someone who may only manage users from handing out, or taking over, a more powerful account.
        requireNotAbove(actor, role);
        Role current = id == null ? null : roles.findById(u.getRoleId());
        if (current != null) requireNotAbove(actor, current);

        if (f.username == null || !f.username.matches("[A-Za-z0-9._-]{3,40}")) {
            throw new IllegalArgumentException("Username needs 3-40 letters, digits, dots, dashes or underscores");
        }
        if (f.fullName == null || f.fullName.trim().isEmpty() || f.fullName.length() > 80) throw new IllegalArgumentException("Full name is required (80 characters at most)");
        boolean hasPassword = f.password != null && !f.password.isEmpty();
        if (id == null && !hasPassword) throw new IllegalArgumentException("Password is required");

        boolean losesAdmin = current != null && current.getName().equals(ADMIN) && u.isEnabled() && (!f.enabled || !role.getName().equals(ADMIN));
        if (losesAdmin && users.countEnabledWithRole(ADMIN) <= 1) throw new IllegalArgumentException("At least one active administrator is needed");

        u.setUsername(f.username);
        u.setFullName(f.fullName.trim());
        u.setEnabled(f.enabled);
        u.setRoleId(role.getId());
        u.setDepartmentId(checked("departments", f.department));
        u.setFacultyId(checked("faculty", f.faculty));
        u.setSectionId(checked("sections", f.section));
        if (hasPassword) u.setPasswordHash(hash(f.password));
        if (id == null) users.insert(u);
        else users.update(u);
        AuditService.log(actor.getUsername(), id == null ? "CREATE_USER" : "UPDATE_USER", u.getUsername() + " as " + role.getName() + (u.isEnabled() ? "" : " (disabled)"));
    }

    /** Creates an account without any permission check; used when the sample data is loaded. */
    public void create(String username, String password, String fullName, String roleName, Long department, Long faculty, Long section) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(hash(password));
        u.setFullName(fullName);
        u.setRoleId(roles.findByName(roleName).getId());
        u.setDepartmentId(department);
        u.setFacultyId(faculty);
        u.setSectionId(section);
        users.insert(u);
    }

    public void changeOwnPassword(LoginUser actor, String current, String next) {
        User u = users.findById(actor.getUserId());
        if (u == null || !Passwords.matches(current, u.getPasswordHash())) throw new IllegalArgumentException("Current password is wrong");
        users.updatePassword(u.getId(), hash(next));
        AuditService.log(actor.getUsername(), "CHANGE_PASSWORD", u.getUsername());
    }

    public void setPermissions(LoginUser actor, long roleId, List<String> permissions) {
        Role r = roles.findById(roleId);
        if (r == null) throw new NotFoundException("Role");
        List<String> clean = new ArrayList<String>();
        for (String p : permissions) {
            if (!Permissions.exists(p)) throw new IllegalArgumentException("Unknown permission " + p);
            if (!clean.contains(p)) clean.add(p);
        }
        if (r.getName().equals(ADMIN) && !(clean.contains(Permissions.ROLE_MANAGE) && clean.contains(Permissions.USER_MANAGE))) {
            throw new IllegalArgumentException("Administrators must keep user and role management");
        }
        roles.setPermissions(roleId, clean);
        AuditService.log(actor.getUsername(), "ROLE_PERMISSIONS", r.getName() + " = " + clean);
    }

    private void requireNotAbove(LoginUser actor, Role role) {
        for (String p : role.getPermissions()) {
            if ((p.equals(Permissions.ROLE_MANAGE) || p.equals(Permissions.USER_MANAGE)) && !actor.has(p)) {
                throw new ForbiddenException("You cannot manage accounts with more power than yours");
            }
        }
    }

    private Long checked(String table, Long id) {
        if (id == null) return null;
        if (!master.exists(table, id.longValue())) throw new IllegalArgumentException("Unknown department, faculty or section");
        return id;
    }


    private static String hash(String raw) {
        if (raw == null || raw.length() < 8 || raw.length() > 64) throw new IllegalArgumentException("Password needs 8 to 64 characters");
        return Passwords.hash(raw);
    }
}
