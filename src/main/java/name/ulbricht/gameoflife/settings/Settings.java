package name.ulbricht.gameoflife.settings;

import java.nio.file.Path;
import java.util.Optional;

import name.ulbricht.gameoflife.model.Rule;

/// The values the application remembers between two starts.
///
/// @param window         position and size of the main window, or empty before the first start
/// @param library        the area with the patterns
/// @param history        the area with the population history
/// @param appearance     the color scheme
/// @param gridVisible    whether the grid is shown
/// @param speed          the speed in generations per second
/// @param rule           the rule the user chose last
/// @param folder         the folder of the last pattern file, or empty
public record Settings(Optional<WindowState> window, Area library, Area history, Appearance appearance,
        boolean gridVisible, int speed, Rule rule, Optional<Path> folder) {

    /// The values of the first start.
    public static final Settings DEFAULTS = new Settings(Optional.empty(), new Area(true, 0.22), new Area(true, 0.84),
            Appearance.SYSTEM, true, 10, Rule.CONWAY, Optional.empty());

    /// An area of the window that can be hidden.
    ///
    /// @param visible whether the area is shown
    /// @param divider the position of its divider, from 0 to 1
    public record Area(boolean visible, double divider) {
    }
}
