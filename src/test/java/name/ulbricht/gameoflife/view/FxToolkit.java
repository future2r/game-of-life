package name.ulbricht.gameoflife.view;

import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/// Runs JavaFX for a test class, with English texts. JavaFX uses its headless platform (`test.jvm.options` in
/// the POM), so the tests need no display and open no window.
public final class FxToolkit implements BeforeAllCallback, AfterAllCallback {

    /// JavaFX can be started only once, and it then runs for all test classes.
    private static boolean started;

    private Locale defaultLocale;

    /// Work for the JavaFX thread that has no result.
    @FunctionalInterface
    public interface Action {

        /// Does the work.
        void run() throws Exception;
    }

    @Override
    public void beforeAll(final ExtensionContext context) throws Exception {
        this.defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
        if (!started) {
            start();
            started = true;
        }
    }

    @Override
    public void afterAll(final ExtensionContext context) {
        Locale.setDefault(this.defaultLocale);
    }

    /// Runs an action on the JavaFX thread and waits for its end.
    public static void runOnFxThread(final Action action) throws Exception {
        callOnFxThread(() -> {
            action.run();
            return null;
        });
    }

    /// Computes a value on the JavaFX thread and waits for it.
    public static <T> T callOnFxThread(final Callable<T> action) throws Exception {
        final var result = new CompletableFuture<T>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (final Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(60, TimeUnit.SECONDS);
    }

    private static void start() throws Exception {
        final var running = new CompletableFuture<Void>();
        // closing a window must not end JavaFX for the tests that follow
        Platform.setImplicitExit(false);
        Platform.startup(() -> running.complete(null));
        running.get(30, TimeUnit.SECONDS);
    }
}
