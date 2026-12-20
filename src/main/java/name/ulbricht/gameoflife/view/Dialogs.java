package name.ulbricht.gameoflife.view;

import java.nio.file.Path;
import java.util.OptionalInt;

/// The questions and messages the main window shows in windows of their own. Tests answer them in code.
interface Dialogs {

    /// What to do with unsaved changes.
    enum UnsavedChoice { SAVE, DISCARD, CANCEL }

    /// Asks for the file to open.
    ///
    /// @param folder the folder to begin with, or `null`
    /// @return the file, or `null` if the user canceled
    Path chooseFileToOpen(Path folder);

    /// Asks for the file to save to.
    ///
    /// @param folder the folder to begin with, or `null`
    /// @return the file, or `null` if the user canceled
    Path chooseFileToSave(Path folder);

    /// Asks whether an existing file may be overwritten.
    ///
    /// @param file the file
    /// @return `true` if it may
    boolean confirmOverwrite(Path file);

    /// Asks what to do with unsaved changes.
    ///
    /// @return the choice
    UnsavedChoice askAboutUnsavedChanges();

    /// Asks for the density of a random world.
    ///
    /// @param percent the density to begin with, in percent
    /// @return the density in percent, or empty if the user canceled
    OptionalInt askForDensity(int percent);

    /// Shows what the application is and on which system it runs.
    ///
    /// @param about the values to show
    void showAbout(AboutInfo about);

    /// Shows an error message.
    ///
    /// @param message the localized message
    void showError(String message);
}
