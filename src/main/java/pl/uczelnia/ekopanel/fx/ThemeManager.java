package pl.uczelnia.ekopanel.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.prefs.Preferences;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;

/**
 * Zarządza arkuszami CSS wszystkich zarejestrowanych scen.
 * Wybór trybu jest zapamiętywany w java.util.prefs.Preferences, a w trybie SYSTEM
 * menedżer reaguje w locie na zmianę schematu kolorów systemu (Platform.Preferences).
 */
public class ThemeManager {
    private static final String PREF_KEY = "themeMode";
    private final Preferences prefs = Preferences.userNodeForPackage(ThemeManager.class);
    private final List<Scene> scenes = new ArrayList<>();
    private ThemeMode mode;

    public ThemeManager() {
        String saved = prefs.get(PREF_KEY, ThemeMode.SYSTEM.name());
        try {
            mode = ThemeMode.valueOf(saved);
        } catch (IllegalArgumentException ex) {
            mode = ThemeMode.SYSTEM;
        }
        Platform.getPreferences().colorSchemeProperty().addListener((obs, oldS, newS) -> {
            if (mode == ThemeMode.SYSTEM) {
                scenes.forEach(this::applyTo);
            }
        });
    }

    public ThemeMode getMode() { return mode; }

    public void setMode(ThemeMode newMode) {
        this.mode = Objects.requireNonNull(newMode);
        prefs.put(PREF_KEY, mode.name());
        scenes.forEach(this::applyTo);
    }

    public void registerScene(Scene scene) {
        if (!scenes.contains(scene)) {
            scenes.add(scene);
        }
        applyTo(scene);
    }

    public void unregisterScene(Scene scene) { scenes.remove(scene); }

    public void applyTo(Scene scene) { applyStylesheets(scene.getStylesheets()); }

    public void styleDialog(Dialog<?> dialog) {
        applyStylesheets(dialog.getDialogPane().getStylesheets());
    }

    private void applyStylesheets(ObservableList<String> stylesheets) {
        boolean dark = mode == ThemeMode.DARK || (mode == ThemeMode.SYSTEM
                && Platform.getPreferences().getColorScheme() == ColorScheme.DARK);
        String base = Objects.requireNonNull(getClass().getResource("/css/base.css")).toExternalForm();
        String palette = Objects.requireNonNull(
                getClass().getResource(dark ? "/css/dark.css" : "/css/light.css")).toExternalForm();
        stylesheets.setAll(base, palette);
    }
}
