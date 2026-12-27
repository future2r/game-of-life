package name.ulbricht.gameoflife.settings;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import name.ulbricht.gameoflife.model.Rule;

/// Keeps the [Settings] in the preferences of the user. Missing and damaged values are replaced by defaults.
public final class SettingsStore {

    private static final String NODE = "name/ulbricht/game-of-life";

    private static final String WINDOW = "window";
    private static final String LIBRARY = "library";
    private static final String HISTORY = "history";

    private static final System.Logger LOGGER = System.getLogger(SettingsStore.class.getName());

    private final Preferences preferences = Preferences.userRoot().node(NODE);

    /// Creates a store for the current user.
    public SettingsStore() {
        // the node is created by its field
    }

    /// Loads the settings.
    ///
    /// @return the stored values, with defaults for what is missing
    public Settings load() {
        final var defaults = Settings.DEFAULTS;
        return new Settings(loadWindow(), loadArea(LIBRARY, defaults.library()), loadArea(HISTORY, defaults.history()),
                loadAppearance(), this.preferences.getBoolean("grid", defaults.gridVisible()),
                this.preferences.getInt("speed", defaults.speed()), loadRule(), loadFolder());
    }

    /// Stores the settings.
    ///
    /// @param settings the values to store
    public void save(final Settings settings) {
        settings.window().ifPresent(this::saveWindow);
        saveArea(LIBRARY, settings.library());
        saveArea(HISTORY, settings.history());
        this.preferences.put("appearance", settings.appearance().name());
        this.preferences.putBoolean("grid", settings.gridVisible());
        this.preferences.putInt("speed", settings.speed());
        this.preferences.put("rule", settings.rule().toString());
        settings.folder().ifPresent(folder -> this.preferences.put("folder", folder.toString()));
        try {
            this.preferences.flush();
        } catch (final BackingStoreException e) {
            LOGGER.log(System.Logger.Level.WARNING, "The settings cannot be stored", e);
        }
    }

    private Optional<WindowState> loadWindow() {
        final var node = this.preferences.node(WINDOW);
        final var window = new WindowState(node.getDouble("x", Double.NaN), node.getDouble("y", Double.NaN),
                node.getDouble("width", Double.NaN), node.getDouble("height", Double.NaN),
                node.getBoolean("maximized", false));
        return Optional.of(window).filter(SettingsStore::isComplete);
    }

    private static boolean isComplete(final WindowState window) {
        // a sum is finite only if every value is
        return Double.isFinite(window.x() + window.y() + window.width() + window.height())
                && window.width() > 0 && window.height() > 0;
    }

    private void saveWindow(final WindowState window) {
        final var node = this.preferences.node(WINDOW);
        node.putDouble("x", window.x());
        node.putDouble("y", window.y());
        node.putDouble("width", window.width());
        node.putDouble("height", window.height());
        node.putBoolean("maximized", window.maximized());
    }

    private Settings.Area loadArea(final String name, final Settings.Area defaults) {
        final var node = this.preferences.node(name);
        final var divider = node.getDouble("divider", defaults.divider());
        return new Settings.Area(node.getBoolean("visible", defaults.visible()),
                divider > 0 && divider < 1 ? divider : defaults.divider());
    }

    private void saveArea(final String name, final Settings.Area area) {
        final var node = this.preferences.node(name);
        node.putBoolean("visible", area.visible());
        node.putDouble("divider", area.divider());
    }

    private Appearance loadAppearance() {
        try {
            return Appearance.valueOf(this.preferences.get("appearance", Settings.DEFAULTS.appearance().name()));
        } catch (IllegalArgumentException _) {
            return Settings.DEFAULTS.appearance();
        }
    }

    private Rule loadRule() {
        try {
            return Rule.parse(this.preferences.get("rule", Settings.DEFAULTS.rule().toString()));
        } catch (IllegalArgumentException _) {
            return Settings.DEFAULTS.rule();
        }
    }

    private Optional<Path> loadFolder() {
        try {
            return Optional.ofNullable(this.preferences.get("folder", null)).map(Path::of);
        } catch (InvalidPathException _) {
            return Optional.empty();
        }
    }
}
