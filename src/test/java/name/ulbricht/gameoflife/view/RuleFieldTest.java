package name.ulbricht.gameoflife.view;

import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Rule;

import static name.ulbricht.gameoflife.view.FxToolkit.callOnFxThread;
import static name.ulbricht.gameoflife.view.FxToolkit.runOnFxThread;
import static name.ulbricht.gameoflife.view.TestWindow.withShownWindow;
import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Chooses rules with the field in the main window.
@ExtendWith(FxToolkit.class)
class RuleFieldTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    @Test
    void ruleFieldChangesTheRuleAndIgnoresInvalidInput() throws Exception {
        final var window = callOnFxThread(TestWindow::new);
        runOnFxThread(() -> {
            final var field = window.ruleField();
            assertEquals("Conway (B3/S23)", field.getEditor().getText());
            field.getEditor().setText("B0/S");
            assertTrue(field.getPseudoClassStates().contains(PseudoClass.getPseudoClass("invalid")));
            field.commitValue();
        });
        runOnFxThread(() -> {
            final var field = window.ruleField();
            assertEquals(Rule.CONWAY, window.rule());
            assertEquals("Conway (B3/S23)", field.getEditor().getText());
            field.getEditor().setText("b36/s23");
            field.commitValue();
            assertEquals(HIGH_LIFE, window.rule());
            assertEquals("HighLife (B36/S23)", field.getEditor().getText());
        });
    }

    @Test
    void clipboardKeysInTheRuleFieldDoNotReachTheMenu() throws Exception {
        withShownWindow(window -> {
            final var field = window.ruleField();
            final var content = new ClipboardContent();
            content.putString("B36/S23");
            Clipboard.getSystemClipboard().setContent(content);
            field.requestFocus();
            field.getEditor().selectAll();
            window.typeCtrl(KeyCode.V);
            assertEquals("B36/S23", field.getEditor().getText());
            assertEquals("", window.dialogs().getError());

            field.getEditor().selectAll();
            window.typeCtrl(KeyCode.C);
            assertEquals("B36/S23", Clipboard.getSystemClipboard().getString());
        });
    }

    @Test
    void worldGetsTheFocusAfterARuleWasChosenFromTheList() throws Exception {
        final var window = callOnFxThread(TestWindow::new);
        final var stage = callOnFxThread(window::show);
        runOnFxThread(() -> {
            window.ruleField().requestFocus();
            window.ruleField().show();
            window.ruleField().getSelectionModel().select(1);
            window.ruleField().hide();
        });
        // the focus changes later on the JavaFX thread
        runOnFxThread(() -> {
            assertEquals(HIGH_LIFE, window.rule());
            assertEquals(window.worldView(), window.scene().getFocusOwner());
            stage.close();
        });
    }

    @Test
    void ruleInUseCanBeChosenWithTheEnterKey() throws Exception {
        assertRuleInUseCanBeChosen(window -> {
            window.ruleField().getEditor().setText("b3/s23");
            window.type(KeyCode.ENTER);
            assertEquals("Conway (B3/S23)", window.ruleField().getEditor().getText());
        });
    }

    @Test
    void ruleInUseCanBeChosenByLeavingTheField() throws Exception {
        assertRuleInUseCanBeChosen(window -> {
            window.ruleField().getEditor().setText("b3/s23");
            window.worldView().requestFocus();
            assertEquals("Conway (B3/S23)", window.ruleField().getEditor().getText());
        });
    }

    @Test
    void ruleInUseCanBeChosenWithAClickInTheList() throws Exception {
        assertRuleInUseCanBeChosen(window -> {
            window.ruleField().show();
            final var list = ((ComboBoxListViewSkin<?>) window.ruleField().getSkin()).getPopupContent();
            list.applyCss();
            ((ListView<?>) list).layout();
            final var line = list.lookupAll(".list-cell").stream().map(ListCell.class::cast)
                    .filter(cell -> "Conway (B3/S23)".equals(cell.getText())).findFirst().orElseThrow();
            line.fireEvent(InputEvents.mouse(MouseEvent.MOUSE_RELEASED, MouseButton.PRIMARY, 5, 5));
            assertFalse(window.ruleField().isShowing());
        });
    }

    @Test
    void ruleInUseCanBeChosenWithTheEnterKeyInTheList() throws Exception {
        assertRuleInUseCanBeChosen(window -> {
            window.ruleField().show();
            window.type(KeyCode.ENTER);
            assertFalse(window.ruleField().isShowing());
        });
    }

    @Test
    void passingTheRuleFieldIsNoChoice() throws Exception {
        withWindow(window -> {
            window.viewModel().changeRule(HIGH_LIFE);
            window.viewModel().showInitialPattern();
            window.ruleField().requestFocus();
            window.worldView().requestFocus();
            window.viewModel().clear();
            assertEquals(HIGH_LIFE, window.rule());
        });
    }

    @Test
    void patternsDoNotChangeThePreferredRule() throws Exception {
        withWindow(window -> {
            window.viewModel().changeRule(HIGH_LIFE);
            window.viewModel().showInitialPattern();
            assertEquals(Rule.CONWAY, window.ruleField().getValue());

            window.<Button>control("newButton").fire();
            assertEquals(HIGH_LIFE, window.ruleField().getValue());
        });
    }

    /// The initial pattern has brought Conway's rule, but the user has chosen another one before.
    private static void assertRuleInUseCanBeChosen(final TestWindow.Action choice) throws Exception {
        withShownWindow(window -> {
            window.viewModel().changeRule(HIGH_LIFE);
            window.viewModel().showInitialPattern();
            window.viewModel().step();
            window.ruleField().requestFocus();
            choice.accept(window);
            assertEquals(1, window.viewModel().getSnapshot().number());
            window.viewModel().clear();
            assertEquals(Rule.CONWAY, window.rule());
        });
    }
}
