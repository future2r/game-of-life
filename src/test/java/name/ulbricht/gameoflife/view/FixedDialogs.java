package name.ulbricht.gameoflife.view;

import java.nio.file.Path;
import java.util.OptionalInt;

/// Answers the dialogs with fixed values and keeps the last error.
final class FixedDialogs implements Dialogs {

    private Path file;
    private UnsavedChoice choice = UnsavedChoice.CANCEL;
    private OptionalInt density = OptionalInt.empty();
    private boolean overwrite;
    private String error = "";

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

    String getError() {
        return this.error;
    }

    @Override
    public Path chooseFileToOpen(final Path folder) {
        return this.file;
    }

    @Override
    public Path chooseFileToSave(final Path folder) {
        return this.file;
    }

    @Override
    public boolean confirmOverwrite(final Path existing) {
        return this.overwrite;
    }

    @Override
    public UnsavedChoice askAboutUnsavedChanges() {
        return this.choice;
    }

    @Override
    public OptionalInt askForDensity(final int percent) {
        return this.density;
    }

    @Override
    public void showError(final String message) {
        this.error = message;
    }
}
