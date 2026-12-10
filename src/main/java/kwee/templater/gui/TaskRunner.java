package kwee.templater.gui;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.concurrent.Task;
import kwee.templater.library.GenerationListener;
import kwee.logger.MyLogger;

/**
 * Centrale runner voor achtergrondtaken (parallelle variant). Elke start()
 * start direct een eigen daemon-thread. Meerdere taken kunnen tegelijk lopen.
 * Gebruik annuleer() om alle lopende taken te stoppen.
 */
public class TaskRunner {
  private static final Logger LOGGER = MyLogger.getLogger();

  /** Callbacks die een tab implementeert om zijn UI bij te werken. */
  public interface Ui {
    default void status(String message) {
    }

    default void progress(long done, long total) {
    }

    default void klaar(String resultaat) {
    }

    default void fout(Throwable ex) {
    }

    default void geannuleerd() {
    }

    default void start() {
    }

    default void finish() {
    }
  }

  private final Set<Task<String>> lopendeTaken = ConcurrentHashMap.newKeySet();

  public boolean isBezig() {
    return !lopendeTaken.isEmpty();
  }

  /** Annuleert alle lopende taken. */
  public void annuleer() {
    for (Task<String> t : lopendeTaken) {
      t.cancel();
    }
  }

  /** Annuleert één specifieke taak. */
  public void annuleer(Task<String> task) {
    if (task != null) {
      task.cancel();
    }
  }

  public void start(String naam, Function<GenerationListener, String> werk,
      Ui ui) {

    final AtomicReference<Task<String>> ref = new AtomicReference<>();

    Task<String> task = new Task<>() {
      @Override
      protected String call() throws Exception {
        GenerationListener listener = new GenerationListener() {
          @Override
          public void status(String message) {
            updateMessage(message);
          }

          @Override
          public void progress(long done, long total) {
            if (total > 0) {
              updateProgress(done, total);
            } else {
              updateProgress(-1, 1);
            }
          }

          @Override
          public boolean isCancelled() {
            Task<String> t = ref.get();
            return t != null && t.isCancelled();
          }

          @Override
          public void log(String message) {
            LOGGER.log(Level.INFO, message);
          }
        };
        return werk.apply(listener);
      }
    };
    ref.set(task);

    task.messageProperty().addListener((o, a, b) -> ui.status(b));
    task.progressProperty().addListener((o, a, b) -> {
      double p = b == null ? -1 : b.doubleValue();
      if (p < 0) {
        ui.progress(-1, 1);
      } else {
        ui.progress(Math.round(p * 100), 100);
      }
    });

    task.setOnSucceeded(ev -> {
      lopendeTaken.remove(task);
      ui.klaar(task.getValue());
      ui.finish();
    });
    task.setOnFailed(ev -> {
      lopendeTaken.remove(task);
      ui.fout(task.getException());
      ui.finish();
    });
    task.setOnCancelled(ev -> {
      lopendeTaken.remove(task);
      ui.geannuleerd();
      ui.finish();
    });

    lopendeTaken.add(task);
    ui.start();
    LOGGER.log(Level.INFO, "=== " + naam + " gestart ===");

    Thread t = new Thread(task, "taak-" + naam);
    t.setDaemon(true);
    t.start();
  }
}