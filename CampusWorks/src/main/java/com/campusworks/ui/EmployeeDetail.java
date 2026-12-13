package com.campusworks.ui;

import com.campusworks.db.Dao;
import com.campusworks.model.Models.*;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.time.LocalDate;

/** Attendance + feedback window for one employee (a Selected application). */
public final class EmployeeDetail {
    private EmployeeDetail() {}

    public static void open(AppRow e) {
        Stage[] h = new Stage[1];
        h[0] = Ui.window("Employee: " + e.studentName(), build(e, h), 940, 680);
    }

    private static void refresh(AppRow e, Stage[] h) { h[0].getScene().setRoot(build(e, h)); }

    private static Parent build(AppRow e, Stage[] h) {
        // ----- attendance -----
        Button present = Ui.button("Mark present", "btn-success", () -> mark(e, "PRESENT", h));
        Button absent = Ui.button("Mark absent", "btn-danger", () -> mark(e, "ABSENT", h));
        VBox hist = new VBox(8);
        for (Att a : Dao.attendance(e.id())) {
            HBox r = new HBox(10, Ui.label(a.date(), "muted"), Ui.badge(a.status()));
            hist.getChildren().add(r);
        }
        if (hist.getChildren().isEmpty()) hist.getChildren().add(Ui.label("No attendance marked yet.", "muted"));
        VBox attCard = Ui.card(Ui.label("Attendance for today (" + LocalDate.now() + ")", "card-title2"),
                new HBox(8, present, absent), Ui.label("History", "field-label"), hist);

        // ----- feedback -----
        int[] rating = {0};
        Label[] stars = new Label[5];
        HBox starRow = new HBox(4);
        for (int i = 0; i < 5; i++) {
            final int v = i + 1;
            stars[i] = new Label("☆");
            stars[i].getStyleClass().add("star");
            stars[i].setOnMouseClicked(ev -> {
                rating[0] = v;
                for (int j = 0; j < 5; j++) stars[j].setText(j < v ? "★" : "☆");
            });
            starRow.getChildren().add(stars[i]);
        }
        TextArea comment = new TextArea();
        comment.setPromptText("Write feedback for this student...");
        comment.setPrefRowCount(3);
        comment.setWrapText(true);
        Button send = Ui.button("Submit feedback", "btn-primary", () -> {
            if (rating[0] == 0) { Ui.error("Please choose a rating from 1 to 5 stars."); return; }
            Dao.addFeedback(e.id(), rating[0], comment.getText().trim());
            refresh(e, h);
        });
        VBox fbHist = new VBox(8);
        for (Fb f : Dao.feedback(e.id())) {
            fbHist.getChildren().add(new VBox(2,
                    Ui.label("★".repeat(f.rating()) + "☆".repeat(5 - f.rating()), "stars-small"),
                    Ui.label(f.comment() == null || f.comment().isBlank() ? "(no comment)" : f.comment(), "card-title2"),
                    Ui.label(f.createdAt(), "muted")));
        }
        if (fbHist.getChildren().isEmpty()) fbHist.getChildren().add(Ui.label("No feedback yet.", "muted"));
        VBox fbCard = Ui.card(Ui.label("Give feedback", "card-title2"), starRow, comment, send,
                Ui.label("History", "field-label"), fbHist);

        HBox cols = new HBox(18, attCard, fbCard);
        HBox.setHgrow(attCard, Priority.ALWAYS);
        HBox.setHgrow(fbCard, Priority.ALWAYS);
        attCard.setPrefWidth(10);
        fbCard.setPrefWidth(10);

        VBox root = new VBox(16, Ui.label(e.studentName(), "h1"),
                Ui.label(e.studentEmail() + "  •  " + e.jobTitle(), "muted"), cols);
        root.getStyleClass().add("dialog");
        ScrollPane sc = Ui.scroll(root);
        sc.getStyleClass().add("dialog");
        return sc;
    }

    private static void mark(AppRow e, String status, Stage[] h) {
        if (!Dao.markAttendance(e.id(), status)) {
            Ui.error("Attendance for today has already been marked for this employee.");
            return;
        }
        refresh(e, h);
    }
}
