package jo.edu.zuj.dlms.ui;

import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import jo.edu.zuj.dlms.api.ApiException;

/** Helpers shared by all screens. */
final class Ui {

    private Ui() {
    }

    /** A call to the server that may throw ApiException. */
    @FunctionalInterface
    interface ApiCall<T> {
        T call() throws ApiException;
    }

    /**
     * Runs an API call on a background thread so the window never freezes,
     * then hands the result back on the Swing thread. Errors are shown in a dialog.
     */
    static <T> void run(Component parent, ApiCall<T> call, Consumer<T> onSuccess) {
        run(parent, call, onSuccess, msg -> error(parent, msg));
    }

    /** Same as above, but the caller decides how to show the error message. */
    static <T> void run(Component parent, ApiCall<T> call, Consumer<T> onSuccess, Consumer<String> onFailure) {
        if (parent != null) {
            parent.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return call.call();
            }

            @Override
            protected void done() {
                if (parent != null) {
                    parent.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String msg = cause instanceof ApiException ? cause.getMessage()
                            : "Unexpected error: " + cause;
                    onFailure.accept(msg);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "DLMS", JOptionPane.INFORMATION_MESSAGE);
    }

    static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "DLMS – Error", JOptionPane.ERROR_MESSAGE);
    }
}
