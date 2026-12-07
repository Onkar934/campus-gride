package com.campusgrid.service;

import com.campusgrid.dao.RoleDao;
import com.campusgrid.dao.RoleDaoImpl;
import com.campusgrid.dao.UserDao;
import com.campusgrid.dao.UserDaoImpl;
import com.campusgrid.model.LoginUser;
import com.campusgrid.model.Role;
import com.campusgrid.model.User;
import com.campusgrid.util.Passwords;
import java.util.HashMap;
import java.util.Map;

/** Signing in, and rebuilding the signed-in user from the database. Five wrong passwords lock a name for five minutes. */
public class AuthService {
    private static final int MAX_FAILURES = 5;
    private static final long LOCK_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_TRACKED = 10000;

    /** failure count and time of the last failure, per login name. */
    private static final Map<String, long[]> failures = new HashMap<String, long[]>();

    private final UserDao users = new UserDaoImpl();
    private final RoleDao roles = new RoleDaoImpl();

    /** The user with this exact username, as the database holds it right now; null if there is none. */
    public LoginUser load(String username) {
        User u = users.findByUsername(username);
        if (u == null) return null;
        Role r = roles.findById(u.getRoleId());
        return r == null ? null : new LoginUser(u, r);
    }

    /** Returns the user when the name and password are right and the account is usable; null otherwise. */
    public LoginUser authenticate(String typed, String password) {
        String key = UserService.loginName(typed);
        if (isLocked(key)) return null;
        User u = users.findByUsername(typed);
        if (u == null) u = users.findByUsername(key);
        if (u == null || !Passwords.matches(password, u.getPasswordHash())) {
            recordFailure(key);
            AuditService.log(key, "LOGIN_FAILED", "Wrong username or password");
            return null;
        }
        if (!u.isEnabled()) return null;
        synchronized (failures) {
            failures.remove(key);
        }
        AuditService.log(u.getUsername(), "LOGIN", "Signed in");
        return load(u.getUsername());
    }

    private boolean isLocked(String key) {
        synchronized (failures) {
            long[] f = failures.get(key);
            return f != null && f[0] >= MAX_FAILURES && f[1] + LOCK_MILLIS > System.currentTimeMillis();
        }
    }

    private void recordFailure(String key) {
        long now = System.currentTimeMillis();
        synchronized (failures) {
            if (failures.size() >= MAX_TRACKED && !failures.containsKey(key)) return;
            long[] f = failures.get(key);
            if (f == null || f[1] + LOCK_MILLIS < now) failures.put(key, new long[] {1, now});
            else failures.put(key, new long[] {f[0] + 1, now});
        }
    }
}
