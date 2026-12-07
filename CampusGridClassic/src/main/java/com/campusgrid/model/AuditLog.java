package com.campusgrid.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AuditLog {
    private LocalDateTime at;
    private String username;
    private String action;
    private String detail;

    public String getAtText() {
        return at.format(DateTimeFormatter.ofPattern("d MMM, HH:mm:ss"));
    }

    public LocalDateTime getAt() { return at; }
    public void setAt(LocalDateTime at) { this.at = at; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
