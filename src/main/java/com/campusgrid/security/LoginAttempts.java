package com.campusgrid.security;

import com.campusgrid.service.AuditService;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Locks a username for five minutes after five wrong passwords, and audits every login. */
@Component
@RequiredArgsConstructor
public class LoginAttempts {
    private static final int MAX_FAILURES = 5;
    private static final int MAX_TRACKED = 10_000;
    private static final Duration LOCK = Duration.ofMinutes(5);

    private record Failures(int count, Instant last) {}

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();
    private final AuditService audit;

    public boolean isLocked(String username) {
        Failures f = failures.get(key(username));
        return f != null && f.count() >= MAX_FAILURES && f.last().plus(LOCK).isAfter(Instant.now());
    }

    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent e) {
        String name = key(e.getAuthentication().getName());
        Instant now = Instant.now();
        if (failures.size() >= MAX_TRACKED) {
            failures.values().removeIf(f -> f.last().plus(LOCK).isBefore(now));
        }
        if (failures.size() < MAX_TRACKED || failures.containsKey(name)) {
            failures.merge(name, new Failures(1, now), (old, one) ->
                    new Failures(old.last().plus(LOCK).isBefore(now) ? 1 : old.count() + 1, now));
        }
        audit.logAs(name, "LOGIN_FAILED", "Wrong username or password");
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent e) {
        failures.remove(key(e.getAuthentication().getName()));
        audit.logAs(e.getAuthentication().getName(), "LOGIN", "Signed in");
    }

    /** "Stuti Ahuja" and "stuti.ahuja" are the same account, so they share one counter. */
    private static String key(String username) {
        return CampusUserDetailsService.loginName(username);
    }
}
