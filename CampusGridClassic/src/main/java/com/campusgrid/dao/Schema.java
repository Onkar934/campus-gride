package com.campusgrid.dao;

import com.campusgrid.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Creates the tables when the application starts for the first time. */
public class Schema {
    private static final String[] TABLES = {
        "CREATE TABLE IF NOT EXISTS departments (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(10) NOT NULL UNIQUE, name VARCHAR(80) NOT NULL, color VARCHAR(9))",
        "CREATE TABLE IF NOT EXISTS buildings (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(10) NOT NULL UNIQUE, name VARCHAR(80) NOT NULL)",
        "CREATE TABLE IF NOT EXISTS floors (id BIGINT AUTO_INCREMENT PRIMARY KEY, building_id BIGINT NOT NULL, level_no INT NOT NULL, name VARCHAR(60) NOT NULL,"
            + " FOREIGN KEY (building_id) REFERENCES buildings(id), UNIQUE (building_id, level_no))",
        "CREATE TABLE IF NOT EXISTS rooms (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(20) NOT NULL UNIQUE, name VARCHAR(60) NOT NULL, type VARCHAR(20) NOT NULL,"
            + " capacity INT NOT NULL, floor_id BIGINT NOT NULL, pos_x INT NOT NULL DEFAULT 420, pos_y INT NOT NULL DEFAULT 220, width INT NOT NULL DEFAULT 160,"
            + " height INT NOT NULL DEFAULT 120, FOREIGN KEY (floor_id) REFERENCES floors(id))",
        "CREATE TABLE IF NOT EXISTS faculty (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(20) NOT NULL UNIQUE, name VARCHAR(80) NOT NULL, department_id BIGINT NOT NULL,"
            + " max_per_day INT NOT NULL DEFAULT 5, max_per_week INT NOT NULL DEFAULT 18, FOREIGN KEY (department_id) REFERENCES departments(id))",
        "CREATE TABLE IF NOT EXISTS sections (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(20) NOT NULL UNIQUE, department_id BIGINT NOT NULL, semester INT NOT NULL,"
            + " strength INT NOT NULL, division VARCHAR(10), FOREIGN KEY (department_id) REFERENCES departments(id))",
        "CREATE TABLE IF NOT EXISTS courses (id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(15) NOT NULL UNIQUE, name VARCHAR(80) NOT NULL, short_name VARCHAR(30) NOT NULL,"
            + " color VARCHAR(9), department_id BIGINT NOT NULL, sessions_per_week INT NOT NULL, block_length INT NOT NULL DEFAULT 1, room_type VARCHAR(20) NOT NULL,"
            + " FOREIGN KEY (department_id) REFERENCES departments(id))",
        "CREATE TABLE IF NOT EXISTS offerings (id BIGINT AUTO_INCREMENT PRIMARY KEY, section_id BIGINT NOT NULL, course_id BIGINT NOT NULL, faculty_id BIGINT NOT NULL,"
            + " batch VARCHAR(10), parallel_group VARCHAR(30), group_size INT, FOREIGN KEY (section_id) REFERENCES sections(id),"
            + " FOREIGN KEY (course_id) REFERENCES courses(id), FOREIGN KEY (faculty_id) REFERENCES faculty(id))",
        "CREATE TABLE IF NOT EXISTS periods (id BIGINT AUTO_INCREMENT PRIMARY KEY, ordinal_no INT NOT NULL UNIQUE, label VARCHAR(10) NOT NULL, start_time VARCHAR(5) NOT NULL,"
            + " end_time VARCHAR(5) NOT NULL, break_after VARCHAR(30))",
        "CREATE TABLE IF NOT EXISTS faculty_unavailability (id BIGINT AUTO_INCREMENT PRIMARY KEY, faculty_id BIGINT NOT NULL, day_no INT NOT NULL, period_no INT NOT NULL,"
            + " FOREIGN KEY (faculty_id) REFERENCES faculty(id), UNIQUE (faculty_id, day_no, period_no))",
        "CREATE TABLE IF NOT EXISTS roles (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(30) NOT NULL UNIQUE, label VARCHAR(60) NOT NULL, color VARCHAR(9))",
        "CREATE TABLE IF NOT EXISTS role_permissions (role_id BIGINT NOT NULL, permission VARCHAR(40) NOT NULL, PRIMARY KEY (role_id, permission),"
            + " FOREIGN KEY (role_id) REFERENCES roles(id))",
        "CREATE TABLE IF NOT EXISTS users (id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(40) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL,"
            + " full_name VARCHAR(80) NOT NULL, enabled BOOLEAN NOT NULL DEFAULT TRUE, role_id BIGINT NOT NULL, department_id BIGINT, faculty_id BIGINT, section_id BIGINT,"
            + " FOREIGN KEY (role_id) REFERENCES roles(id))",
        "CREATE TABLE IF NOT EXISTS timetables (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(80) NOT NULL, status VARCHAR(12) NOT NULL, created_at DATETIME NOT NULL,"
            + " created_by VARCHAR(40), placed INT NOT NULL, total INT NOT NULL, quality INT NOT NULL, took_ms BIGINT NOT NULL)",
        "CREATE TABLE IF NOT EXISTS schedule_entries (id BIGINT AUTO_INCREMENT PRIMARY KEY, timetable_id BIGINT NOT NULL, offering_id BIGINT NOT NULL, room_id BIGINT NOT NULL,"
            + " day_no INT NOT NULL, start_period INT NOT NULL, block_length INT NOT NULL, FOREIGN KEY (timetable_id) REFERENCES timetables(id),"
            + " FOREIGN KEY (offering_id) REFERENCES offerings(id), FOREIGN KEY (room_id) REFERENCES rooms(id))",
        "CREATE TABLE IF NOT EXISTS audit_log (id BIGINT AUTO_INCREMENT PRIMARY KEY, at DATETIME NOT NULL, username VARCHAR(40), action VARCHAR(40), detail VARCHAR(300))"
    };

    public static void create() throws SQLException {
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement()) {
            for (String sql : TABLES) st.executeUpdate(sql);
        }
    }
}
