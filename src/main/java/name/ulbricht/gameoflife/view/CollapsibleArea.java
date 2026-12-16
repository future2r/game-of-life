package name.ulbricht.gameoflife.view;

import javafx.beans.property.BooleanProperty;
import javafx.scene.Node;
import javafx.scene.control.SplitPane;

import name.ulbricht.gameoflife.settings.Settings;

/// One of the two sides of a split pane that can be hidden. It comes back with the size it had before.
final class CollapsibleArea {

    private final SplitPane splitPane;
    private final Node content;
    private final int index;
    private final BooleanProperty visible;
    private double divider;

    /// Connects an area with the property that shows and hides it.
    ///
    /// @param splitPane the split pane, which contains the area and one other node
    /// @param content   the content of the area
    /// @param visible   whether the area is shown
    CollapsibleArea(final SplitPane splitPane, final Node content, final BooleanProperty visible) {
        this.splitPane = splitPane;
        this.content = content;
        this.index = splitPane.getItems().indexOf(content);
        this.visible = visible;
        this.divider = splitPane.getDividerPositions()[0];
        visible.subscribe(this::show);
    }

    /// Returns whether the area is shown, and where its divider is.
    ///
    /// @return the state to store
    Settings.Area getState() {
        return new Settings.Area(this.visible.get(),
                isShown() ? this.splitPane.getDividerPositions()[0] : this.divider);
    }

    /// Restores a stored state.
    ///
    /// @param state the stored state
    void setState(final Settings.Area state) {
        this.divider = state.divider();
        if (isShown()) {
            this.splitPane.setDividerPositions(this.divider);
        }
        this.visible.set(state.visible());
    }

    private boolean isShown() {
        return this.splitPane.getItems().contains(this.content);
    }

    private void show(final boolean shown) {
        if (shown && !isShown()) {
            this.splitPane.getItems().add(this.index, this.content);
            this.splitPane.setDividerPositions(this.divider);
        } else if (!shown && isShown()) {
            this.divider = this.splitPane.getDividerPositions()[0];
            this.splitPane.getItems().remove(this.content);
        }
    }
}
