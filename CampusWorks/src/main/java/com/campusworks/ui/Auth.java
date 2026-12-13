package com.campusworks.ui;

import com.campusworks.App;
import com.campusworks.db.Dao;
import com.campusworks.model.Models.User;
import com.campusworks.util.Session;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/** Splash, login, register and forgot-password screens. */
public final class Auth {
    private Auth() {}

    // ---------- splash ----------
    public static Parent splash() {
        // To use your own logo image, replace the emoji label with: new ImageView(new Image(...))
        Label icon = Ui.label("🎓", "splash-icon");
        Label title = Ui.label("CampusWorks", "splash-logo");
        Label sub = Ui.label("Student part-time work & opportunities", "splash-sub");
        ProgressBar bar = new ProgressBar();
        bar.setPrefWidth(220);
        VBox v = new VBox(14, icon, title, sub, bar);
        v.setAlignment(Pos.CENTER);
        v.getStyleClass().add("splash");
        FadeTransition f = new FadeTransition(Duration.seconds(1.2), v);
        f.setFromValue(0);
        f.setToValue(1);
        f.play();
        return v;
    }

    // ---------- layout helpers ----------
    private static Parent split(Node formBox) {
        VBox brand = new VBox(16,
                Ui.label("🎓", "splash-icon"),
                Ui.label("CampusWorks", "splash-logo"),
                Ui.label("Find part-time work that fits around your classes. Apply, get hired, "
                        + "and track your progress, all in one place.", "brand-text"));
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand-panel");
        brand.setPrefWidth(440);
        brand.setMinWidth(440);

        StackPane right = new StackPane(formBox);
        right.setPadding(new Insets(30));
        ScrollPane sc = new ScrollPane(right);
        sc.setFitToWidth(true);
        sc.setFitToHeight(true);
        sc.getStyleClass().add("auth-scroll");

        HBox root = new HBox(brand, sc);
        HBox.setHgrow(sc, Priority.ALWAYS);
        return root;
    }

    private static VBox form(String title, String sub, Node... kids) {
        VBox v = new VBox(14, Ui.label(title, "form-title"), Ui.label(sub, "muted"));
        v.getChildren().addAll(kids);
        v.setMaxWidth(380);
        v.setPrefWidth(380);
        return v;
    }

    private static VBox field(String label, Control input) {
        return new VBox(5, Ui.label(label, "field-label"), input);
    }

    private static Hyperlink link(String text, Runnable r) {
        Hyperlink h = new Hyperlink(text);
        h.setOnAction(e -> r.run());
        return h;
    }

    private static Button wide(String text, Runnable r) {
        Button b = Ui.button(text, "btn-primary", r);
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    // ---------- login ----------
    public static Parent login() {
        TextField email = new TextField();
        email.setPromptText("you@college.edu");
        PasswordField pw = new PasswordField();
        pw.setPromptText("Your password");
        Label err = Ui.label("", "error");

        Runnable go = () -> {
            if (email.getText().isBlank() || pw.getText().isEmpty()) {
                err.setText("Enter your email and password.");
                return;
            }
            User u = Dao.login(email.getText().trim(), pw.getText());
            if (u == null) {
                err.setText("Invalid email or password.");
                return;
            }
            Session.user = u;
            App.go(u.role().equals("ADMIN") ? AdminApp.build(u) : StudentApp.build(u));
        };
        pw.setOnAction(e -> go.run());

        HBox links = new HBox(link("Forgot password?", () -> App.go(forgot())), Ui.spacer(),
                link("Create an account", () -> App.go(register())));
        return split(form("Welcome back 👋", "Sign in to continue to CampusWorks.",
                field("Email", email), field("Password", pw), err, wide("Sign in", go), links,
                Ui.label("First time here? The default admin is admin@campus.com / admin123", "muted")));
    }

    // ---------- register ----------
    public static Parent register() {
        TextField name = new TextField();
        name.setPromptText("Full name");
        TextField email = new TextField();
        email.setPromptText("you@college.edu");
        TextField phone = new TextField();
        phone.setPromptText("10-digit mobile number");
        PasswordField pw = new PasswordField();
        pw.setPromptText("At least 6 characters");
        PasswordField pw2 = new PasswordField();
        pw2.setPromptText("Repeat password");

        ToggleGroup g = new ToggleGroup();
        ToggleButton st = new ToggleButton("Student");
        ToggleButton ad = new ToggleButton("Admin");
        for (ToggleButton t : new ToggleButton[]{st, ad}) {
            t.setToggleGroup(g);
            t.getStyleClass().add("seg");
        }
        st.setSelected(true);
        g.selectedToggleProperty().addListener((o, a, b) -> { if (b == null) a.setSelected(true); });

        File[] resume = {null};
        Label fileName = Ui.label("No file chosen", "muted");
        Button pick = Ui.button("Upload PDF resume", "btn-ghost", () -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF files", "*.pdf"));
            File f = fc.showOpenDialog(null);
            if (f != null) {
                resume[0] = f;
                fileName.setText(f.getName());
            }
        });
        VBox resumeBox = new VBox(5, Ui.label("Resume (required for students)", "field-label"),
                new HBox(10, pick, fileName));
        resumeBox.visibleProperty().bind(st.selectedProperty());
        resumeBox.managedProperty().bind(st.selectedProperty());

        Label err = Ui.label("", "error");
        Runnable submit = () -> {
            String n = name.getText().trim(), em = email.getText().trim(), ph = phone.getText().trim();
            boolean student = st.isSelected();
            String problem = null;
            if (!n.matches("[A-Za-z .'-]{2,}")) problem = "Enter a valid name (letters only).";
            else if (!em.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) problem = "Enter a valid email address.";
            else if (!ph.matches("\\d{10}")) problem = "Phone number must be exactly 10 digits.";
            else if (pw.getText().length() < 6) problem = "Password must be at least 6 characters.";
            else if (!pw.getText().equals(pw2.getText())) problem = "Passwords do not match.";
            else if (student && resume[0] == null) problem = "Please upload your resume (PDF).";
            if (problem != null) { err.setText(problem); return; }
            try {
                String saved = null;
                if (student) {
                    Files.createDirectories(Path.of("resumes"));
                    Path dest = Path.of("resumes", System.currentTimeMillis() + "_" + resume[0].getName());
                    Files.copy(resume[0].toPath(), dest);
                    saved = dest.toString();
                }
                Dao.register(n, em, ph, pw.getText(), student ? "STUDENT" : "ADMIN", saved);
                Ui.info("Account created. Please sign in.");
                App.go(login());
            } catch (IllegalStateException ex) {
                err.setText(ex.getMessage());
            } catch (Exception ex) {
                err.setText("Could not register: " + ex.getMessage());
            }
        };

        VBox f = form("Create your account", "It takes less than a minute.",
                new VBox(5, Ui.label("I am a", "field-label"), new HBox(8, st, ad)),
                field("Full name", name), field("Email", email), field("Phone", phone),
                field("Password", pw), field("Confirm password", pw2), resumeBox, err,
                wide("Create account", submit), link("Already have an account? Sign in", () -> App.go(login())));
        return split(f);
    }

    // ---------- forgot password ----------
    public static Parent forgot() {
        TextField email = new TextField();
        email.setPromptText("Registered email");
        TextField phone = new TextField();
        phone.setPromptText("Registered phone number");
        PasswordField pw = new PasswordField();
        pw.setPromptText("New password (6+ characters)");
        Label err = Ui.label("", "error");
        Runnable go = () -> {
            if (pw.getText().length() < 6) { err.setText("New password must be at least 6 characters."); return; }
            if (Dao.resetPassword(email.getText().trim(), phone.getText().trim(), pw.getText())) {
                Ui.info("Password updated. You can sign in now.");
                App.go(login());
            } else err.setText("Email and phone do not match any account.");
        };
        return split(form("Reset password", "Confirm your email and phone to set a new password.",
                field("Email", email), field("Phone", phone), field("New password", pw), err,
                wide("Update password", go), link("Back to sign in", () -> App.go(login()))));
    }
}
