package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import kwee.templater.library.AppState;
import kwee.templater.main.UserSetting;

class MailHandlingTabTest {

  @BeforeAll
  static void initJavaFX() {
    try {
      Platform.startup(() -> {
      });
    } catch (IllegalStateException e) {
    }
  }

  private <T> T onFxThread(java.util.concurrent.Callable<T> actie)
      throws Exception {
    CountDownLatch latch = new CountDownLatch(1);
    AtomicReference<T> ref = new AtomicReference<>();
    AtomicReference<Throwable> fout = new AtomicReference<>();
    Platform.runLater(() -> {
      try {
        ref.set(actie.call());
      } catch (Throwable t) {
        fout.set(t);
      } finally {
        latch.countDown();
      }
    });
    if (!latch.await(5, TimeUnit.SECONDS)) {
      throw new AssertionError("FX-thread timeout");
    }
    if (fout.get() != null) {
      throw new AssertionError("FX-fout", fout.get());
    }
    return ref.get();
  }

  private AppState maakState() {
    UserSetting settings = Mockito.mock(UserSetting.class);
    return new AppState(settings);
  }

  @Test
  void bouwInhoud_bevatAlleVerwerkingsknoppen() throws Exception {
    AppState state = maakState();
    MailHandlingTab tab = new MailHandlingTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    assertNotNull(inhoud);

    assertNotNull(zoekKnop(inhoud, "Mail samenvatting"));
    assertNotNull(zoekKnop(inhoud, "Dovecot ACL's"));
    assertNotNull(zoekKnop(inhoud, "Mail accounts check"));
    assertNotNull(zoekKnop(inhoud, "Verplaats mailfolders voor accounts"));
  }

  @Test
  void bouwInhoud_bevatStatusEnProgress() throws Exception {
    AppState state = maakState();
    MailHandlingTab tab = new MailHandlingTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    assertNotNull(inhoud.lookup(".progress-bar"));
    assertNotNull(zoekKnop(inhoud, "Annuleer"));
  }

  @Test
  void excelPathLabel_updateBijStateWijziging() throws Exception {
    AppState state = maakState();
    MailHandlingTab tab = new MailHandlingTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);

    // Zoek het label met de Excel-pad
    Label excelLabel = zoekLabel(inhoud, "Geen bestand gekozen");
    assertNotNull(excelLabel);

    onFxThread(() -> {
      state.setExcelBestand("C:\\data.xlsx");
      return null;
    });
    Label nieuwLabel = zoekLabel(inhoud, "C:\\data.xlsx");
    assertNotNull(nieuwLabel);
  }

  private Button zoekKnop(Node root, String tekst) {
    if (root instanceof Button b && tekst.equals(b.getText())) {
      return b;
    }
    if (root instanceof javafx.scene.Parent p) {
      for (Node kind : p.getChildrenUnmodifiable()) {
        Button b = zoekKnop(kind, tekst);
        if (b != null) {
          return b;
        }
      }
    }
    return null;
  }

  private Label zoekLabel(Node root, String tekst) {
    if (root instanceof Label l && tekst.equals(l.getText())) {
      return l;
    }
    if (root instanceof javafx.scene.Parent p) {
      for (Node kind : p.getChildrenUnmodifiable()) {
        Label l = zoekLabel(kind, tekst);
        if (l != null) {
          return l;
        }
      }
    }
    return null;
  }
}