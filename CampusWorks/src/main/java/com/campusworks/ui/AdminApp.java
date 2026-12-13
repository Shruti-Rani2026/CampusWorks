package com.campusworks.ui;

import com.campusworks.App;
import com.campusworks.db.Dao;
import com.campusworks.model.Models.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

public final class AdminApp {
    private AdminApp() {}

    public static Parent build(User u) {
        LinkedHashMap<String, Supplier<Node>> pages = new LinkedHashMap<>();
        pages.put("➕  Post Opportunity", () -> post(u));
        pages.put("📌  My Postings", () -> postings(u));
        pages.put("👥  Employees", AdminApp::employees);
        pages.put("📈  Reports", AdminApp::reports);
        pages.put("🔔  Notifications", () -> Ui.notices(u.id()));
        return new Shell(u, "Administrator", pages);
    }

    // ---------- post ----------
    private static Node post(User u) {
        TextField title = new TextField();
        title.setPromptText("e.g. Library Assistant");
        TextArea desc = new TextArea();
        desc.setPromptText("What will the student do?");
        desc.setPrefRowCount(4);
        desc.setWrapText(true);
        TextField pay = new TextField();
        pay.setPromptText("Pay per hour (₹)");
        TextField hours = new TextField();
        hours.setPromptText("Hours per week");
        TextField loc = new TextField();
        loc.setPromptText("Location");
        Label err = Ui.label("", "error");

        Runnable publish = () -> {
            try {
                String t = title.getText().trim(), d = desc.getText().trim(), l = loc.getText().trim();
                if (t.length() < 3 || d.length() < 10 || l.isEmpty()) {
                    err.setText("Title (3+ chars), description (10+ chars) and location are required.");
                    return;
                }
                double p = Double.parseDouble(pay.getText().trim());
                int h = Integer.parseInt(hours.getText().trim());
                if (p <= 0 || h <= 0 || h > 40) {
                    err.setText("Pay must be above 0 and hours between 1 and 40.");
                    return;
                }
                Dao.postJob(u.id(), t, d, p, h, l);
                title.clear(); desc.clear(); pay.clear(); hours.clear(); loc.clear(); err.setText("");
                Ui.info("Published! Students can see it right away.");
            } catch (NumberFormatException ex) {
                err.setText("Pay and hours must be numbers.");
            }
        };
        VBox form = Ui.card(lab("Title", title), lab("Description", desc),
                new HBox(12, grow(lab("Pay per hour (₹)", pay)), grow(lab("Hours per week", hours))),
                lab("Location", loc), err, Ui.button("Publish opportunity", "btn-primary", publish));
        form.setMaxWidth(680);
        return Ui.page("Post an Opportunity", "It goes live to students immediately.", form);
    }

    private static VBox lab(String text, Control c) { return new VBox(5, Ui.label(text, "field-label"), c); }
    private static VBox grow(VBox v) { HBox.setHgrow(v, Priority.ALWAYS); return v; }

    // ---------- postings ----------
    private static Node postings(User u) {
        VBox list = new VBox(14);
        fillPostings(list, u);
        return Ui.page("My Postings", "Everything you've posted, with live status.", list);
    }

    private static void fillPostings(VBox list, User u) {
        list.getChildren().clear();
        List<Job> jobs = Dao.postedBy(u.id());
        if (jobs.isEmpty()) list.getChildren().add(Ui.empty("You haven't posted anything yet."));
        for (Job j : jobs) {
            HBox head = new HBox(10, Ui.label(j.title(), "card-title"), Ui.badge(j.status()));
            head.setAlignment(Pos.CENTER_LEFT);
            FlowPane chips = new FlowPane(8, 8, Ui.chip("₹" + (int) j.pay() + " / hour"),
                    Ui.chip(j.hours() + " hrs / week"), Ui.chip("📍 " + j.location()), Ui.chip("Posted " + j.createdAt()));
            HBox actions = new HBox(8, Ui.button("View applicants (" + j.applicants() + ")", "btn-primary", () -> applicants(j)));
            if (j.status().equals("PENDING"))
                actions.getChildren().add(Ui.button("Approve", "btn-success", () -> { Dao.setJobStatus(j.id(), "APPROVED"); fillPostings(list, u); }));
            if (j.status().equals("APPROVED"))
                actions.getChildren().add(Ui.button("Close posting", "btn-danger", () -> { Dao.setJobStatus(j.id(), "CLOSED"); fillPostings(list, u); }));
            list.getChildren().add(Ui.card(head, Ui.label(j.description(), "muted"), chips, actions));
        }
    }

    // ---------- applicants ----------
    private static void applicants(Job j) {
        VBox list = new VBox(12);
        fillApplicants(list, j);
        ScrollPane sc = Ui.scroll(list);
        VBox root = new VBox(14, Ui.label("Applicants: " + j.title(), "h2"), sc);
        VBox.setVgrow(sc, Priority.ALWAYS);
        root.getStyleClass().add("dialog");
        Ui.window("Applicants", root, 760, 560);
    }

    private static void fillApplicants(VBox list, Job j) {
        list.getChildren().clear();
        List<AppRow> apps = Dao.byJob(j.id());
        if (apps.isEmpty()) list.getChildren().add(Ui.empty("No one has applied yet."));
        for (AppRow a : apps) {
            HBox head = new HBox(10, Ui.label(a.studentName(), "card-title2"), Ui.badge(a.status()));
            head.setAlignment(Pos.CENTER_LEFT);
            Button resume = Ui.button("Open resume", "btn-ghost", () -> App.open(a.resume()));
            resume.setDisable(a.resume() == null);
            HBox acts = new HBox(8, resume,
                    status(a, "Shortlist", "SHORTLISTED", "btn-warn", list, j),
                    status(a, "Select", "SELECTED", "btn-success", list, j),
                    status(a, "Reject", "REJECTED", "btn-danger", list, j));
            list.getChildren().add(Ui.card(head, Ui.label(a.studentEmail() + "  •  applied " + a.appliedAt(), "muted"), acts));
        }
    }

    private static Button status(AppRow a, String text, String value, String style, VBox list, Job j) {
        Button b = Ui.button(text, style, () -> { Dao.setStatus(a.id(), value); fillApplicants(list, j); });
        b.setDisable(a.status().equals(value));
        return b;
    }

    // ---------- employees ----------
    private static Node employees() {
        VBox list = new VBox(14);
        List<AppRow> emps = Dao.employees();
        if (emps.isEmpty()) list.getChildren().add(Ui.empty("Selected students will appear here."));
        for (AppRow a : emps) {
            HBox row = new HBox(10, new VBox(3, Ui.label(a.studentName(), "card-title"),
                    Ui.label(a.jobTitle() + "  •  " + a.studentEmail(), "muted")),
                    Ui.spacer(), Ui.button("Open", "btn-primary", () -> EmployeeDetail.open(a)));
            row.setAlignment(Pos.CENTER_LEFT);
            VBox c = Ui.card(row);
            c.getStyleClass().add("card-click");
            c.setOnMouseClicked(e -> EmployeeDetail.open(a));
            list.getChildren().add(c);
        }
        return Ui.page("Employees", "Selected students. Click one to mark attendance and give feedback.", list);
    }

    // ---------- reports ----------
    private record Rep(String title, String icon, String[] headers, String sql) {}

    private static Node reports() {
        String jobs = "SELECT title,pay,hours_per_week,location,status FROM opportunities";
        String apps = "SELECT u.name,u.email,o.title,a.status,a.applied_at FROM applications a "
                + "JOIN users u ON u.id=a.student_id JOIN opportunities o ON o.id=a.opportunity_id";
        String[] jh = {"Title", "Pay/hr", "Hours/wk", "Location", "Status"};
        String[] ah = {"Student", "Email", "Opportunity", "Status", "Applied on"};
        List<Rep> reps = List.of(
                new Rep("Total Students", "🎓", new String[]{"Name", "Email", "Phone", "Joined"},
                        "SELECT name,email,phone,created_at FROM users WHERE role='STUDENT'"),
                new Rep("Total Opportunities", "💼", jh, jobs),
                new Rep("Total Applications", "📨", ah, apps),
                new Rep("Selected Employees", "✅", ah, apps + " WHERE a.status='SELECTED'"),
                new Rep("Approved Opportunities", "🟢", jh, jobs + " WHERE status='APPROVED'"),
                new Rep("Closed Opportunities", "🔒", jh, jobs + " WHERE status='CLOSED'"));
        FlowPane fp = new FlowPane(18, 18);
        for (Rep r : reps) {
            List<String[]> rows = Dao.rows(r.sql());
            VBox c = Ui.card(Ui.label(r.icon(), "stat-icon"), Ui.label(String.valueOf(rows.size()), "stat"),
                    Ui.label(r.title(), "card-title2"), Ui.label("Click to view the list", "muted"));
            c.setPrefWidth(250);
            c.getStyleClass().add("card-click");
            c.setOnMouseClicked(e -> Ui.table(r.title(), r.headers(), rows));
            fp.getChildren().add(c);
        }
        return Ui.page("Reports", "Six quick views of what's happening on campus.", fp);
    }
}
