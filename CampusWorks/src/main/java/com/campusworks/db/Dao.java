package com.campusworks.db;

import com.campusworks.model.Models.*;
import com.campusworks.util.Hash;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Every database query in one place. */
public final class Dao {
    private Dao() {}

    private interface RS<T> { T map(ResultSet r) throws SQLException; }

    private static <T> List<T> q(String sql, RS<T> m, Object... p) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            try (ResultSet r = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (r.next()) out.add(m.map(r));
                return out;
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private static int x(String sql, Object... p) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            return ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static String pretty(String s) {
        return s == null || s.isEmpty() ? "" : s.charAt(0) + s.substring(1).toLowerCase();
    }

    // ---------- users ----------
    private static final RS<User> USER = r -> new User(r.getInt(1), r.getString(2), r.getString(3),
            r.getString(4), r.getString(5), r.getString(6));

    public static void register(String name, String email, String phone, String pass, String role, String resume) {
        if (!q("SELECT id FROM users WHERE email=?", r -> r.getInt(1), email.toLowerCase()).isEmpty())
            throw new IllegalStateException("This email is already registered.");
        x("INSERT INTO users(name,email,phone,password_hash,role,resume_path) VALUES(?,?,?,?,?,?)",
                name, email.toLowerCase(), phone, Hash.sha256(pass), role, resume);
    }

    public static User login(String email, String pass) {
        return q("SELECT id,name,email,phone,role,resume_path FROM users WHERE email=? AND password_hash=?",
                USER, email.toLowerCase(), Hash.sha256(pass)).stream().findFirst().orElse(null);
    }

    public static boolean resetPassword(String email, String phone, String newPass) {
        return x("UPDATE users SET password_hash=? WHERE email=? AND phone=?",
                Hash.sha256(newPass), email.toLowerCase(), phone) > 0;
    }

    // ---------- notifications ----------
    public static void push(int userId, String msg) {
        x("INSERT INTO notifications(user_id,message) VALUES(?,?)", userId, msg);
    }

    public static List<Notice> notices(int userId) {
        return q("SELECT id,message,is_read,created_at FROM notifications WHERE user_id=? ORDER BY id DESC",
                r -> new Notice(r.getInt(1), r.getString(2), r.getInt(3) == 1, r.getString(4)), userId);
    }

    public static void markRead(int id) { x("UPDATE notifications SET is_read=1 WHERE id=?", id); }

    // ---------- opportunities ----------
    private static List<Job> jobs(String where, Object... p) {
        return q("SELECT o.id,o.title,o.description,o.pay,o.hours_per_week,o.location,o.status,o.posted_by,"
                        + "(SELECT COUNT(*) FROM applications a WHERE a.opportunity_id=o.id),o.created_at "
                        + "FROM opportunities o " + where + " ORDER BY o.id DESC",
                r -> new Job(r.getInt(1), r.getString(2), r.getString(3), r.getDouble(4), r.getInt(5),
                        r.getString(6), r.getString(7), r.getInt(8), r.getInt(9), r.getString(10)), p);
    }

    public static List<Job> postedBy(int adminId) { return jobs("WHERE o.posted_by=?", adminId); }
    public static List<Job> openJobs() { return jobs("WHERE o.status='APPROVED'"); }

    public static void postJob(int adminId, String title, String desc, double pay, int hours, String loc) {
        x("INSERT INTO opportunities(title,description,pay,hours_per_week,location,status,posted_by) VALUES(?,?,?,?,?,'APPROVED',?)",
                title, desc, pay, hours, loc, adminId);
    }

    public static void setJobStatus(int id, String status) { x("UPDATE opportunities SET status=? WHERE id=?", status, id); }

    // ---------- applications ----------
    private static List<AppRow> apps(String where, Object... p) {
        return q("SELECT a.id,a.opportunity_id,a.student_id,a.status,o.title,u.name,u.email,u.resume_path,a.applied_at "
                        + "FROM applications a JOIN opportunities o ON o.id=a.opportunity_id JOIN users u ON u.id=a.student_id "
                        + where + " ORDER BY a.id DESC",
                r -> new AppRow(r.getInt(1), r.getInt(2), r.getInt(3), r.getString(4), r.getString(5),
                        r.getString(6), r.getString(7), r.getString(8), r.getString(9)), p);
    }

    public static List<AppRow> byStudent(int studentId) { return apps("WHERE a.student_id=?", studentId); }
    public static List<AppRow> byJob(int jobId) { return apps("WHERE a.opportunity_id=?", jobId); }
    public static List<AppRow> employees() { return apps("WHERE a.status='SELECTED'"); }
    public static AppRow app(int id) { return apps("WHERE a.id=?", id).get(0); }

    public static void apply(int jobId, int studentId, String studentName) {
        Job j = jobs("WHERE o.id=?", jobId).get(0);
        try {
            x("INSERT INTO applications(opportunity_id,student_id) VALUES(?,?)", jobId, studentId);
        } catch (RuntimeException e) {
            throw new IllegalStateException("You have already applied for this job.");
        }
        push(studentId, "You applied for \"" + j.title() + "\".");
        push(j.postedBy(), studentName + " applied for \"" + j.title() + "\".");
    }

    public static void setStatus(int appId, String status) {
        x("UPDATE applications SET status=? WHERE id=?", status, appId);
        AppRow a = app(appId);
        push(a.studentId(), "Your application for \"" + a.jobTitle() + "\" is now " + pretty(status) + ".");
    }

    // ---------- attendance & feedback ----------
    /** Returns false when today's attendance has already been marked. */
    public static boolean markAttendance(int appId, String status) {
        String today = LocalDate.now().toString();
        if (!q("SELECT 1 FROM attendance WHERE application_id=? AND att_date=?", r -> r.getInt(1), appId, today).isEmpty())
            return false;
        x("INSERT INTO attendance(application_id,att_date,status) VALUES(?,?,?)", appId, today, status);
        return true;
    }

    public static List<Att> attendance(int appId) {
        return q("SELECT att_date,status FROM attendance WHERE application_id=? ORDER BY att_date DESC",
                r -> new Att(r.getString(1), r.getString(2)), appId);
    }

    public static void addFeedback(int appId, int rating, String comment) {
        x("INSERT INTO feedback(application_id,rating,comment) VALUES(?,?,?)", appId, rating, comment);
        AppRow a = app(appId);
        push(a.studentId(), "New feedback (" + rating + "/5) for \"" + a.jobTitle() + "\".");
    }

    public static List<Fb> feedback(int appId) {
        return q("SELECT rating,comment,created_at FROM feedback WHERE application_id=? ORDER BY id DESC",
                r -> new Fb(r.getInt(1), r.getString(2), r.getString(3)), appId);
    }

    // ---------- reports ----------
    public static List<String[]> rows(String sql, Object... p) {
        return q(sql, r -> {
            int n = r.getMetaData().getColumnCount();
            String[] row = new String[n];
            for (int i = 0; i < n; i++) row[i] = String.valueOf(r.getObject(i + 1));
            return row;
        }, p);
    }
}
