package name.ulbricht.gameoflife.view;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javafx.scene.control.TextField;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import name.ulbricht.gameoflife.Messages;
import name.ulbricht.gameoflife.pattern.Pattern;
import name.ulbricht.gameoflife.pattern.PatternLibrary;

/// Shows the built-in patterns by category, with a search field. A click on a pattern chooses it.
public final class LibraryView extends VBox {

    private final TextField searchField = new TextField();
    private final TreeView<Entry> tree = new TreeView<>(new TreeItem<>());
    private final List<Group> groups = List.of(PatternLibrary.Category.values()).stream().map(Group::of).toList();

    private Consumer<Pattern> onPatternChosen = _ -> { };

    /// A line of the tree.
    ///
    /// @param text    the localized name
    /// @param pattern the pattern, or `null` for a category
    record Entry(String text, Pattern pattern) {
    }

    /// A category with its patterns.
    ///
    /// @param title    the line of the category
    /// @param patterns the lines of the patterns
    private record Group(Entry title, List<Entry> patterns) {

        static Group of(final PatternLibrary.Category category) {
            return new Group(new Entry(Messages.format("library." + category.name()), null), category.ids().stream()
                    .map(id -> new Entry(Messages.format("library." + id), PatternLibrary.load(id))).toList());
        }
    }

    /// Creates the view with all patterns.
    public LibraryView() {
        getStyleClass().add("library-view");
        this.searchField.setPromptText(Messages.format("library.search"));
        this.searchField.setAccessibleText(Messages.format("library.search"));
        this.searchField.textProperty().subscribe(this::showMatches);

        this.tree.setShowRoot(false);
        this.tree.setCellFactory(_ -> new EntryCell());
        this.tree.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                choose(this.tree.getSelectionModel().getSelectedItem());
            }
        });
        VBox.setVgrow(this.tree, Priority.ALWAYS);
        getChildren().addAll(this.searchField, this.tree);
    }

    /// Sets what happens when a pattern is chosen.
    ///
    /// @param action receives the pattern
    void setOnPatternChosen(final Consumer<Pattern> action) {
        this.onPatternChosen = action;
    }

    /// Returns the field that takes text input.
    ///
    /// @return the search field
    TextField getSearchField() {
        return this.searchField;
    }

    /// Returns the tree with the categories and the patterns that match the search.
    ///
    /// @return the tree
    TreeView<Entry> getTree() {
        return this.tree;
    }

    private void showMatches(final String search) {
        final var wanted = search.strip().toLowerCase(Locale.getDefault());
        final var items = this.tree.getRoot().getChildren();
        items.clear();
        for (final var group : this.groups) {
            final var item = new TreeItem<>(group.title());
            item.setExpanded(true);
            group.patterns().stream()
                    .filter(entry -> entry.text().toLowerCase(Locale.getDefault()).contains(wanted))
                    .forEach(entry -> item.getChildren().add(new TreeItem<>(entry)));
            if (!item.isLeaf()) {
                items.add(item);
            }
        }
    }

    private void choose(final TreeItem<Entry> item) {
        if (item != null && item.getValue().pattern() != null) {
            this.onPatternChosen.accept(item.getValue().pattern());
        }
    }

    private final class EntryCell extends TreeCell<Entry> {

        EntryCell() {
            setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY) {
                    choose(getTreeItem());
                }
            });
        }

        @Override
        protected void updateItem(final Entry entry, final boolean empty) {
            super.updateItem(entry, empty);
            if (empty || entry == null) {
                setText(null);
                setGraphic(null);
            } else {
                setText(entry.text());
                setGraphic(entry.pattern() == null ? null : new PatternThumbnail(entry.pattern().cells()));
            }
        }
    }
}
