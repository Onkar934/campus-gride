package com.campusgrid.service;

import com.campusgrid.model.AuditLog;
import com.campusgrid.repo.AuditLogRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository repo;

    @Transactional
    public void log(String action, String detail) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        logAs(a == null ? "system" : a.getName(), action, detail);
    }

    @Transactional
    public void logAs(String username, String action, String detail) {
        AuditLog l = new AuditLog();
        l.setAt(LocalDateTime.now());
        l.setUsername(cut(username, 40));
        l.setAction(cut(action, 40));
        l.setDetail(cut(detail, 300));
        repo.save(l);
    }

    private static String cut(String s, int n) {
        return s == null ? "" : s.length() <= n ? s : s.substring(0, n);
    }
}
