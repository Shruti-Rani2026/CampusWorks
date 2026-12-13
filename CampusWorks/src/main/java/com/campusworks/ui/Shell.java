package com.campusworks.ui;

import com.campusworks.App;
import com.campusworks.model.Models.User;
import com.campusworks.util.Session;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Dashboard frame: dark sidebar on the left, page content on the right. */
public class Shell extends BorderPane {
    public Shell(User u, String roleLabel, LinkedHashMap<String, Supplier<Node>> pages) {
        VBox side = new VBox(6);
        side.getStyleClass().add("sidebar");
        side.setPrefWidth(250);
        side.setMinWidth(250);

        Label logo = Ui.label("🎓 CampusWorks", "side-logo");
        Label name = Ui.label(u.name(), "side-name");
        Label role = Ui.label(roleLabel, "side-role");
        VBox who = new VBox(2, name, role);
        who.getStyleClass().add("side-who");
        side.getChildren().addAll(logo, who);

        StackPane content = new StackPane();
        content.getStyleClass().add("content");
        setCenter(content);

        ToggleGroup group = new ToggleGroup();
        ToggleButton first = null;
        for (Map.Entry<String, Supplier<Node>> e : pages.entrySet()) {
            ToggleButton b = new ToggleButton(e.getKey());
            b.setToggleGroup(group);
            b.getStyleClass().add("nav-btn");
            b.setMaxWidth(Double.MAX_VALUE);
            b.setAlignment(Pos.CENTER_LEFT);
            b.setOnAction(ev -> {
                b.setSelected(true);
                content.getChildren().setAll(e.getValue().get());
            });
            side.getChildren().add(b);
            if (first == null) first = b;
        }

        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        Button out = Ui.button("Log out", "btn-ghost-light", () -> {
            Session.user = null;
            App.go(Auth.login());
        });
        out.setMaxWidth(Double.MAX_VALUE);
        side.getChildren().addAll(grow, out);
        setLeft(side);

        if (first != null) first.fire();
    }
}
