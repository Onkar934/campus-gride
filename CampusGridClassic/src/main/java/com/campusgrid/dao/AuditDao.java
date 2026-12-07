package com.campusgrid.dao;

import com.campusgrid.model.AuditLog;
import java.util.List;

public interface AuditDao {
    void insert(String username, String action, String detail);

    List<AuditLog> latest(int count);
}
