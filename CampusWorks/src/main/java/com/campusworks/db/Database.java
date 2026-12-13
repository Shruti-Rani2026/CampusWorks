package com.campusworks.db;

import java.sql.*;

/** Embedded SQLite: no server to install. The file campusworks.db is created next to the app. */
public final class Database {
    private Database() {}
    private static final String URL = "jdbc:sqlite:campusworks.db";

    public static Connection get() throws SQLException { return DriverManager.getConnection(URL); }

    public static void init() {
        int admins;
        try (Connection c = get(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, "
                    + "email TEXT UNIQUE NOT NULL, phone TEXT, password_hash TEXT NOT NULL, role TEXT NOT NULL, "
                    + "resume_path TEXT, created_at TEXT DEFAULT (datetime('now','localtime')))");
            s.execute("CREATE TABLE IF NOT EXISTS opportunities(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, "
                    + "description TEXT, pay REAL, hours_per_week INTEGER, location TEXT, status TEXT DEFAULT 'APPROVED', "
                    + "posted_by INTEGER, created_at TEXT DEFAULT (datetime('now','localtime')))");
            s.execute("CREATE TABLE IF NOT EXISTS applications(id INTEGER PRIMARY KEY AUTOINCREMENT, opportunity_id INTEGER, "
                    + "student_id INTEGER, status TEXT DEFAULT 'APPLIED', applied_at TEXT DEFAULT (datetime('now','localtime')), "
                    + "UNIQUE(opportunity_id, student_id))");
            s.execute("CREATE TABLE IF NOT EXISTS notifications(id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER, "
                    + "message TEXT, is_read INTEGER DEFAULT 0, created_at TEXT DEFAULT (datetime('now','localtime')))");
            s.execute("CREATE TABLE IF NOT EXISTS attendance(id INTEGER PRIMARY KEY AUTOINCREMENT, application_id INTEGER, "
                    + "att_date TEXT, status TEXT, UNIQUE(application_id, att_date))");
            s.execute("CREATE TABLE IF NOT EXISTS feedback(id INTEGER PRIMARY KEY AUTOINCREMENT, application_id INTEGER, "
                    + "rating INTEGER, comment TEXT, created_at TEXT DEFAULT (datetime('now','localtime')))");
            try (ResultSet r = s.executeQuery("SELECT COUNT(*) FROM users WHERE role='ADMIN'")) { admins = r.getInt(1); }
        } catch (SQLException e) { throw new RuntimeException(e); }
        if (admins == 0) Dao.register("Campus Admin", "admin@campus.com", "9999999999", "admin123", "ADMIN", null);
    }
}
