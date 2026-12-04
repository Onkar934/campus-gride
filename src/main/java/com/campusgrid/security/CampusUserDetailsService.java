package com.campusgrid.security;

import com.campusgrid.repo.AppUserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CampusUserDetailsService implements UserDetailsService {
    private final AppUserRepository users;
    private final LoginAttempts attempts;

    /**
     * Teachers may sign in with their name as shown in the timetable: "Stuti Ahuja" or "Prof. Stuti Ahuja"
     * finds the account "stuti.ahuja".
     */
    public static String loginName(String typed) {
        if (typed == null) return "";
        String s = typed.trim().toLowerCase(Locale.ROOT).replaceFirst("^(dr|prof|mr|mrs|ms)\\.?\\s+", "");
        return s.replaceAll("\\s+", ".");
    }

    @Override
    @Transactional(readOnly = true)
    public CampusUser loadUserByUsername(String username) {
        return users.findByUsername(username)
                .or(() -> users.findByUsername(loginName(username)))
                .map(u -> new CampusUser(u, !attempts.isLocked(username)))
                .orElseThrow(() -> new UsernameNotFoundException("No such user"));
    }
}
