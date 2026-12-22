package sloptify.service;

import javax.swing.SwingUtilities;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

// Runs background tasks and updates Swing UI
public final class AsyncTaskRunner {

    private AsyncTaskRunner() {
    }

    public static <T> void run(
            String taskName,
            Callable<T> backgroundWork,
            Consumer<T> onSuccessUi,
            Consumer<Exception> onErrorUi
    ) {
        Thread worker = new Thread(() -> {
            try {
                T result = backgroundWork.call();
                SwingUtilities.invokeLater(() -> {
                    if (onSuccessUi != null) {
                        onSuccessUi.accept(result);
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (onErrorUi != null) {
                        onErrorUi.accept(ex);
                    }
                });
            }
        }, "db-worker-" + taskName);
        worker.setDaemon(true);
        worker.start();
    }
}
