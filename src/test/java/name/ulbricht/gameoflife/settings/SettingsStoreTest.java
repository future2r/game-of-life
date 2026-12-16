package name.ulbricht.gameoflife.settings;

import java.nio.file.Path;
import java.util.Optional;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.model.Rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsStoreTest {

    @BeforeEach
    void clearPreferences() {
        InMemoryPreferencesFactory.reset();
    }

    @Test
    void firstStartUsesTheDefaults() {
        assertEquals(Settings.DEFAULTS, new SettingsStore().load());
    }

    @Test
    void loadsWhatWasSaved() {
        final var settings = new Settings(Optional.of(new WindowState(-100, 20, 900, 600, true)),
                new Settings.Area(false, 0.3), new Settings.Area(true, 0.7), Appearance.DARK, false, 42,
                Rule.parse("B36/S23"), Optional.of(Path.of("patterns").toAbsolutePath()));
        new SettingsStore().save(settings);

        assertEquals(settings, new SettingsStore().load());
    }

    @Test
    void damagedValuesAreReplacedByDefaults() {
        final var node = Preferences.userRoot().node("name/ulbricht/game-of-life");
        node.put("appearance", "PINK");
        node.put("rule", "B0/S");
        node.put("speed", "fast");
        node.node("library").put("divider", "7");
        node.node("window").put("width", "900");

        assertEquals(Settings.DEFAULTS, new SettingsStore().load());
    }
}
