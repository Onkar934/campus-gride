package com.campusgrid.service;

import com.campusgrid.dao.AuditDao;
import com.campusgrid.dao.AuditDaoImpl;
import com.campusgrid.model.AuditLog;
import java.util.List;

public class AuditService {
    private static final AuditDao dao = new AuditDaoImpl();

    public static void log(String username, String action, String detail) {
        dao.insert(username == null ? "system" : username, action, detail);
    }

    public static List<AuditLog> latest() {
        return dao.latest(200);
    }
}
