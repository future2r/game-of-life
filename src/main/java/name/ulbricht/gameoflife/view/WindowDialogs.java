package name.ulbricht.gameoflife.view;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalInt;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

import name.ulbricht.gameoflife.Messages;

/// Shows the dialogs in modal windows.
final class WindowDialogs implements Dialogs {

    private final Node owner;

    /// Creates the dialogs.
    ///
    /// @param owner a node of the window the dialogs belong to
    WindowDialogs(final Node owner) {
        this.owner = owner;
    }

    @Override
    public Path chooseFileToOpen(final Path folder) {
        return toPath(createFileChooser(folder).showOpenDialog(this.owner.getScene().getWindow()));
    }

    @Override
    public Path chooseFileToSave(final Path folder) {
        return toPath(createFileChooser(folder).showSaveDialog(this.owner.getScene().getWindow()));
    }

    @Override
    public boolean confirmOverwrite(final Path file) {
        final var overwrite = new ButtonType(Messages.format("overwrite.confirm"), ButtonData.YES);
        final var alert = new Alert(Alert.AlertType.CONFIRMATION,
                Messages.format("overwrite.question", file.getFileName()), overwrite, ButtonType.CANCEL);
        prepare(alert);
        return alert.showAndWait().filter(answer -> answer == overwrite).isPresent();
    }

    @Override
    public UnsavedChoice askAboutUnsavedChanges() {
        final var save = new ButtonType(Messages.format("unsaved.save"), ButtonData.YES);
        final var discard = new ButtonType(Messages.format("unsaved.discard"), ButtonData.NO);
        final var alert = new Alert(Alert.AlertType.CONFIRMATION, Messages.format("unsaved.question"), save, discard,
                ButtonType.CANCEL);
        prepare(alert);
        final var answer = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (answer == save) {
            return UnsavedChoice.SAVE;
        }
        return answer == discard ? UnsavedChoice.DISCARD : UnsavedChoice.CANCEL;
    }

    @Override
    public OptionalInt askForDensity(final int percent) {
        final var pane = new DensityPane(percent);
        final var dialog = new Dialog<ButtonType>();
        dialog.setDialogPane(pane);
        prepare(dialog);
        dialog.setTitle(Messages.format("random.title"));
        return dialog.showAndWait().filter(answer -> answer == pane.getFillButton()).isPresent()
                ? OptionalInt.of(pane.getPercent())
                : OptionalInt.empty();
    }

    @Override
    public void showAbout(final AboutInfo about) {
        final var dialog = new Dialog<ButtonType>();
        dialog.setDialogPane(new AboutPane(about));
        prepare(dialog);
        dialog.setTitle(Messages.format("about.title"));
        dialog.showAndWait();
    }

    @Override
    public void showError(final String message) {
        final var alert = new Alert(Alert.AlertType.ERROR, message);
        prepare(alert);
        alert.showAndWait();
    }

    private void prepare(final Dialog<?> dialog) {
        dialog.initOwner(this.owner.getScene().getWindow());
        dialog.setTitle(Messages.format("application.title"));
        dialog.setHeaderText(null);
        // the dialog takes over the style sheets of its owner, but not the color scheme
        dialog.getDialogPane().getScene().getPreferences().setColorScheme(
                this.owner.getScene().getPreferences().getColorScheme());
    }

    private static FileChooser createFileChooser(final Path folder) {
        final var chooser = new FileChooser();
        chooser.getExtensionFilters().addAll(
                new ExtensionFilter(Messages.format("file.patterns"), "*.rle"),
                new ExtensionFilter(Messages.format("file.all"), "*.*"));
        // the system dialog fails for a folder that no longer exists
        if (folder != null && Files.isDirectory(folder)) {
            chooser.setInitialDirectory(folder.toFile());
        }
        return chooser;
    }

    private static Path toPath(final File file) {
        return file == null ? null : file.toPath();
    }
}
