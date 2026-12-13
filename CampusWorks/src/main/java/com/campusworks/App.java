package com.campusworks;

import com.campusworks.db.Database;
import com.campusworks.ui.Auth;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;

public class App extends Application {
    private static Scene scene;
    private static HostServices hosts;

    @Override
    public void start(Stage stage) {
        Database.init();
        hosts = getHostServices();
        scene = new Scene(Auth.splash(), 1120, 720);
        scene.getStylesheets().add(css());
        stage.setTitle("CampusWorks");
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.setScene(scene);
        stage.show();
        PauseTransition wait = new PauseTransition(Duration.seconds(2.5));
        wait.setOnFinished(e -> go(Auth.login()));
        wait.play();
    }

    public static void go(Parent root) { scene.setRoot(root); }
    public static String css() { return App.class.getResource("/style.css").toExternalForm(); }
    public static void open(String path) { if (path != null) hosts.showDocument(new File(path).toURI().toString()); }
    public static void main(String[] args) { launch(args); }
}
