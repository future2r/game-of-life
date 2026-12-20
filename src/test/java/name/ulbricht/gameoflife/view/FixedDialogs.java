package name.ulbricht.gameoflife.view;

import java.nio.file.Path;
import java.util.OptionalInt;

/// Answers the dialogs with fixed values and keeps what they were called with.
final class FixedDialogs implements Dialogs {

    private Path file;
    private UnsavedChoice choice = UnsavedChoice.CANCEL;
    private OptionalInt density = OptionalInt.empty();
    private boolean overwrite;
    private boolean asked;
    private int offeredDensity;
    private Path folder;
    private String error = "";
    private AboutInfo about;

    void setFile(final Path file) {
        this.file = file;
    }

    void setChoice(final UnsavedChoice choice) {
        this.choice = choice;
    }

    void setDensity(final OptionalInt density) {
        this.density = density;
    }

    void setOverwrite(final boolean overwrite) {
        this.overwrite = overwrite;
    }

    /// Tells whether there was a question about unsaved changes.
    boolean wasAsked() {
        return this.asked;
    }

    /// Returns the density the last question began with, in percent.
    int getOfferedDensity() {
        return this.offeredDensity;
    }

    Path getFolder() {
        return this.folder;
    }

    String getError() {
        return this.error;
    }

    /// Returns what the last About dialog showed, or `null` if there was none.
    AboutInfo getAbout() {
        return this.about;
    }

    @Override
    public Path chooseFileToOpen(final Path folder) {
        this.folder = folder;
        return this.file;
    }

    @Override
    public Path chooseFileToSave(final Path folder) {
        this.folder = folder;
        return this.file;
    }

    @Override
    public boolean confirmOverwrite(final Path existing) {
        return this.overwrite;
    }

    @Override
    public UnsavedChoice askAboutUnsavedChanges() {
        this.asked = true;
        return this.choice;
    }

    @Override
    public OptionalInt askForDensity(final int percent) {
        this.offeredDensity = percent;
        return this.density;
    }

    @Override
    public void showAbout(final AboutInfo shown) {
        this.about = shown;
    }

    @Override
    public void showError(final String message) {
        this.error = message;
    }
}
