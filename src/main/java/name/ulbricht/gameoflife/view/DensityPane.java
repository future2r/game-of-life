package name.ulbricht.gameoflife.view;

import javafx.fxml.FXML;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;

import name.ulbricht.gameoflife.Messages;

/// The content of the dialog that asks for the density of a random fill.
final class DensityPane extends DialogPane {

    @FXML
    private Slider slider;
    @FXML
    private Label valueLabel;
    @FXML
    private ButtonType fillButton;

    /// Creates the content.
    ///
    /// @param percent the density to start with
    DensityPane(final int percent) {
        Fxml.loadInto(this);
        this.slider.setValue(percent);
    }

    @FXML
    private void initialize() {
        this.slider.valueProperty().subscribe(value ->
                this.valueLabel.setText(Messages.format("random.value", value.intValue())));
    }

    /// Returns the button that confirms the density.
    ///
    /// @return the button type
    ButtonType getFillButton() {
        return this.fillButton;
    }

    /// Returns the chosen density.
    ///
    /// @return the density in percent
    int getPercent() {
        return (int) this.slider.getValue();
    }
}
