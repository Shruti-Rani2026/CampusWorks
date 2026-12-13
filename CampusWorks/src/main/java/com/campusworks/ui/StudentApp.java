package com.campusworks.ui;

import com.campusworks.db.Dao;
import com.campusworks.model.Models.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class StudentApp {
    private StudentApp() {}

    public static Parent build(User u) {
        LinkedHashMap<String, Supplier<Node>> pages = new LinkedHashMap<>();
        pages.put("🔎  Browse Opportunities", () -> browse(u));
        pages.put("📄  My Applications", () -> applications(u));
        pages.put("📊  My Work", () -> work(u));
        pages.put("🔔  Notifications", () -> Ui.notices(u.id()));
        return new Shell(u, "Student", pages);
    }

    private static Node browse(User u) {
        Set<Integer> applied = Dao.byStudent(u.id()).stream().map(AppRow::jobId).collect(Collectors.toSet());
        VBox list = new VBox(14);
        List<VBox> cards = new ArrayList<>();
        for (Job j : Dao.openJobs()) {
            Button ap = Ui.button("Apply now", "btn-primary", () -> {});
            if (applied.contains(j.id())) {
                ap.setText("Applied ✓");
                ap.setDisable(true);
            } else {
                ap.setOnAction(e -> {
                    if (u.resume() == null || u.resume().isBlank()) {
                        Ui.error("Please add a resume to your profile before applying.");
                        return;
                    }
                    try {
                        Dao.apply(j.id(), u.id(), u.name());
                        ap.setText("Applied ✓");
                        ap.setDisable(true);
                        Ui.info("Application sent for \"" + j.title() + "\".");
                    } catch (IllegalStateException ex) {
                        Ui.error(ex.getMessage());
                    }
                });
            }
            HBox head = new HBox(10, Ui.label(j.title(), "card-title"), Ui.spacer(), ap);
            head.setAlignment(Pos.CENTER_LEFT);
            FlowPane chips = new FlowPane(8, 8, Ui.chip("₹" + (int) j.pay() + " / hour"),
                    Ui.chip(j.hours() + " hrs / week"), Ui.chip("📍 " + j.location()));
            VBox c = Ui.card(head, Ui.label(j.description(), "muted"), chips);
            c.setUserData((j.title() + " " + j.description() + " " + j.location()).toLowerCase());
            cards.add(c);
            list.getChildren().add(c);
        }
        if (cards.isEmpty()) list.getChildren().add(Ui.empty("No open opportunities right now. Check back soon."));

        TextField search = new TextField();
        search.setPromptText("🔍  Search by title, description or location");
        search.textProperty().addListener((o, a, b) -> {
            String s = b.toLowerCase().trim();
            for (VBox c : cards) {
                boolean show = ((String) c.getUserData()).contains(s);
                c.setVisible(show);
                c.setManaged(show);
            }
        });
        VBox body = new VBox(14, search, list);
        return Ui.page("Browse Opportunities", "Open part-time jobs posted by your college.", body);
    }

    private static Node applications(User u) {
        VBox list = new VBox(14);
        List<AppRow> mine = Dao.byStudent(u.id());
        if (mine.isEmpty()) list.getChildren().add(Ui.empty("You haven't applied anywhere yet."));
        for (AppRow a : mine) {
            HBox row = new HBox(10, Ui.label(a.jobTitle(), "card-title"), Ui.spacer(), Ui.badge(a.status()));
            row.setAlignment(Pos.CENTER_LEFT);
            list.getChildren().add(Ui.card(row, Ui.label("Applied on " + a.appliedAt(), "muted")));
        }
        return Ui.page("My Applications", "Track every application from Applied to Selected.", list);
    }

    /** Attendance and feedback for jobs where the student was selected. */
    private static Node work(User u) {
        VBox list = new VBox(14);
        List<AppRow> sel = Dao.byStudent(u.id()).stream().filter(a -> a.status().equals("SELECTED")).toList();
        if (sel.isEmpty()) list.getChildren().add(Ui.empty("Once you're selected for a job, your attendance and feedback appear here."));
        for (AppRow a : sel) {
            List<Att> at = Dao.attendance(a.id());
            List<Fb> fb = Dao.feedback(a.id());
            long present = at.stream().filter(x -> x.status().equals("PRESENT")).count();
            double avg = fb.stream().mapToInt(Fb::rating).average().orElse(0);

            FlowPane stats = new FlowPane(8, 8, Ui.chip("Present: " + present),
                    Ui.chip("Absent: " + (at.size() - present)));
            if (!fb.isEmpty()) stats.getChildren().add(Ui.chip(String.format("Avg rating: %.1f ★", avg)));

            FlowPane hist = new FlowPane(8, 8);
            for (Att x : at) hist.getChildren().add(new HBox(6, Ui.label(x.date(), "muted"), Ui.badge(x.status())));
            if (at.isEmpty()) hist.getChildren().add(Ui.label("No attendance marked yet.", "muted"));

            VBox fbBox = new VBox(8);
            for (Fb f : fb) {
                fbBox.getChildren().add(Ui.card(
                        Ui.label("★".repeat(f.rating()) + "☆".repeat(5 - f.rating()), "stars-small"),
                        Ui.label(f.comment() == null || f.comment().isBlank() ? "(no comment)" : f.comment(), "card-title2"),
                        Ui.label(f.createdAt(), "muted")));
            }
            if (fb.isEmpty()) fbBox.getChildren().add(Ui.label("No feedback yet.", "muted"));

            list.getChildren().add(Ui.card(Ui.label(a.jobTitle(), "card-title"), stats,
                    Ui.label("Attendance history", "field-label"), hist,
                    Ui.label("Feedback", "field-label"), fbBox));
        }
        return Ui.page("My Work", "Your attendance record and the feedback you've received.", list);
    }
}
