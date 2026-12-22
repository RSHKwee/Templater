package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TaskRunnerTest {
  @BeforeAll
  static void initJavaFX() {
    try {
      Platform.startup(() -> {
      });
    } catch (IllegalStateException e) {
      // Toolkit al gestart
    }
  }

  @AfterAll
  static void stopJavaFX() {
    Platform.exit();
  }

  @Test
  void uiInterfaceDefaults_doenNiets() {
    TaskRunner.Ui ui = new TaskRunner.Ui() {
    };
    ui.status("x");
    ui.progress(1, 2);
    ui.klaar("ok");
    ui.fout(new RuntimeException("x"));
    ui.geannuleerd();
    ui.start();
    ui.finish();
    assertNotNull(ui);
  }

  @Test
  void isBezig_isFalseBijStart() {
    TaskRunner runner = new TaskRunner();
    assertFalse(runner.isBezig());
  }

  @Test
  void annuleer_zonderTaken_doetNiets() {
    TaskRunner runner = new TaskRunner();
    runner.annuleer();
    assertFalse(runner.isBezig());
  }

  @Test
  void annuleer_nullTask_doetNiets() {
    TaskRunner runner = new TaskRunner();
    runner.annuleer(null);
    assertFalse(runner.isBezig());
  }

  @Test
  void start_roeptUiStartEnKlaarAan() throws Exception {
    TaskRunner runner = new TaskRunner();
    CountDownLatch klaar = new CountDownLatch(1);
    AtomicReference<String> resultaat = new AtomicReference<>();
    AtomicReference<Throwable> fout = new AtomicReference<>();

    TaskRunner.Ui ui = new TaskRunner.Ui() {
      @Override
      public void klaar(String r) {
        resultaat.set(r);
        klaar.countDown();
      }

      @Override
      public void fout(Throwable ex) {
        fout.set(ex);
        klaar.countDown();
      }
    };

    runner.start("test", listener -> "resultaat", ui);

    assertTrue(klaar.await(5, TimeUnit.SECONDS));
    assertNull(fout.get());
    assertTrue("resultaat".equals(resultaat.get()));
    assertFalse(runner.isBezig());
  }

  @Test
  void start_metException_roeptFoutAan() throws Exception {
    TaskRunner runner = new TaskRunner();
    CountDownLatch klaar = new CountDownLatch(1);
    AtomicReference<Throwable> fout = new AtomicReference<>();

    TaskRunner.Ui ui = new TaskRunner.Ui() {
      @Override
      public void fout(Throwable ex) {
        fout.set(ex);
        klaar.countDown();
      }
    };

    runner.start("faal", listener -> {
      throw new RuntimeException("boom");
    }, ui);

    assertTrue(klaar.await(5, TimeUnit.SECONDS));
    assertTrue(fout.get() instanceof RuntimeException);
    assertTrue(fout.get().getMessage().equals("boom"));
  }

  @Test
  void listener_isCancelled_geeftFalseZonderAnnulering() throws Exception {
    TaskRunner runner = new TaskRunner();
    CountDownLatch klaar = new CountDownLatch(1);
    AtomicReference<Boolean> cancelled = new AtomicReference<>();

    TaskRunner.Ui ui = new TaskRunner.Ui() {
      @Override
      public void klaar(String r) {
        klaar.countDown();
      }
    };

    runner.start("cancel-check", listener -> {
      cancelled.set(listener.isCancelled());
      return "ok";
    }, ui);

    assertTrue(klaar.await(5, TimeUnit.SECONDS));
    assertFalse(cancelled.get());
  }

  @Test
  void annuleer_tijdensTaak_roeptGeannuleerdAan() throws Exception {
    TaskRunner runner = new TaskRunner();
    CountDownLatch gestart = new CountDownLatch(1);
    CountDownLatch klaar = new CountDownLatch(1);
    AtomicReference<Boolean> wasCancelled = new AtomicReference<>();

    TaskRunner.Ui ui = new TaskRunner.Ui() {
    };

    runner.start("lang", listener -> {
      gestart.countDown();
      long deadline = System.currentTimeMillis() + 5000;
      while (System.currentTimeMillis() < deadline) {
        if (listener.isCancelled()) {
          wasCancelled.set(true);
          break;
        }
        try {
          Thread.sleep(100);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }
      klaar.countDown();
      return "done";
    }, ui);

    assertTrue(gestart.await(5, TimeUnit.SECONDS));
    runner.annuleer();

    assertTrue(klaar.await(5, TimeUnit.SECONDS));
    assertNotNull(wasCancelled.get(), "wasCancelled moet gezet zijn");
    assertTrue(wasCancelled.get());
  }
}