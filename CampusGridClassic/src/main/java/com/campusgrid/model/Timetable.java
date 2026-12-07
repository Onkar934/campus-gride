package com.campusgrid.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Timetable {
    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String ARCHIVED = "ARCHIVED";

    private long id;
    private String name;
    private String status = DRAFT;
    private LocalDateTime createdAt;
    private String createdBy;
    private int placed;
    private int total;
    private int quality;
    private long tookMs;

    public String getCreatedText() {
        return createdAt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"));
    }

    public String getStatusLabel() {
        return status.charAt(0) + status.substring(1).toLowerCase();
    }

    public String getStatusLower() {
        return status.toLowerCase();
    }

    public double getSeconds() { return tookMs / 1000.0; }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public int getPlaced() { return placed; }
    public void setPlaced(int placed) { this.placed = placed; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public int getQuality() { return quality; }
    public void setQuality(int quality) { this.quality = quality; }
    public long getTookMs() { return tookMs; }
    public void setTookMs(long tookMs) { this.tookMs = tookMs; }
}
