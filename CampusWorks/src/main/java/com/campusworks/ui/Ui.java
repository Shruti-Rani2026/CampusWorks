package com.campusworks.ui;

import com.campusworks.App;
import com.campusworks.db.Dao;
import com.campusworks.model.Models.Notice;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

/** Small building blocks so every screen looks consistent. */
public final class Ui {
    private Ui() {}

    public static Label label(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        l.setWrapText(true);
        return l;
    }

    public static Label badge(String status) {
        Label l = new Label(Dao.pretty(status));
        l.getStyleClass().addAll("badge", "badge-" + status.toLowerCase());
        return l;
    }

    public static Label chip(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("chip");
        return l;
    }

    public static VBox card(Node... children) {
        VBox v = new VBox(10, children);
        v.getStyleClass().add("card");
        return v;
    }

    public static Button button(String text, String styleClass, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().addAll("btn", styleClass);
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static ScrollPane scroll(Node content) {
        ScrollPane s = new ScrollPane(content);
        s.setFitToWidth(true);
        s.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return s;
    }

    public static Node empty(String msg) {
        VBox v = card(label("Nothing here yet", "card-title2"), label(msg, "muted"));
        return v;
    }

    /** Standard page: big title, subtitle, scrolling body. */
    public static VBox page(String title, String sub, Node body) {
        if (body instanceof Region r) r.setPadding(new Insets(4, 10, 20, 4));
        ScrollPane sc = scroll(body);
        VBox v = new VBox(18, new VBox(2, label(title, "h1"), label(sub, "muted")), sc);
        VBox.setVgrow(sc, Priority.ALWAYS);
        return v;
    }

    public static void info(String m) { show(Alert.AlertType.INFORMATION, m); }
    public static void error(String m) { show(Alert.AlertType.WARNING, m); }

    private static void show(Alert.AlertType t, String m) {
        Alert a = new Alert(t, m);
        a.setHeaderText(null);
        a.setTitle("CampusWorks");
        a.showAndWait();
    }

    public static Stage window(String title, Parent root, double w, double h) {
        Stage s = new Stage();
        s.initModality(Modality.APPLICATION_MODAL);
        s.setTitle(title);
        Scene sc = new Scene(root, w, h);
        sc.getStylesheets().add(App.css());
        s.setScene(sc);
        s.show();
        return s;
    }

    public static void table(String title, String[] headers, List<String[]> rows) {
        TableView<String[]> t = new TableView<>(FXCollections.observableArrayList(rows));
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        t.setPlaceholder(new Label("Nothing to show yet."));
        for (int i = 0; i < headers.length; i++) {
            final int idx = i;
            TableColumn<String[], String> c = new TableColumn<>(headers[i]);
            c.setCellValueFactory(d -> new SimpleStringProperty(d.getValue()[idx]));
            t.getColumns().add(c);
        }
        VBox root = new VBox(14, label(title + "  (" + rows.size() + ")", "h2"), t);
        VBox.setVgrow(t, Priority.ALWAYS);
        root.getStyleClass().add("dialog");
        window(title, root, 840, 520);
    }

    /** Notifications page shared by students and admin. Unread = gold left edge, clears when opened. */
    public static Node notices(int userId) {
        VBox list = new VBox(12);
        List<Notice> all = Dao.notices(userId);
        if (all.isEmpty()) list.getChildren().add(empty("You're all caught up."));
        for (Notice n : all) {
            VBox c = card(label(n.message(), "card-title2"), label(n.createdAt(), "muted"));
            c.getStyleClass().add("card-click");
            if (!n.read()) c.getStyleClass().add("notice-unread");
            c.setOnMouseClicked(e -> {
                if (!n.read()) Dao.markRead(n.id());
                c.getStyleClass().remove("notice-unread");
            });
            list.getChildren().add(c);
        }
        return page("Notifications", "Unread items have a gold edge. Click one to mark it as read.", list);
    }
}
