package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import kwee.templater.library.AppState;
import kwee.templater.main.UserSetting;

class ContextTabTest {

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
  void bouwInhoud_bevatAlleKnoppen() throws Exception {
    AppState state = maakState();
    ContextTab tab = new ContextTab(state, null, null);
    Node inhoud = onFxThread(tab::bouwInhoud);
    assertNotNull(inhoud);

    // Zoek knoppen op tekst
    Button generateBtn = zoekKnop(inhoud, "Genereren");
    Button generateAllBtn = zoekKnop(inhoud, "Alles genereren");
    Button cancelBtn = zoekKnop(inhoud, "Annuleer");
    assertNotNull(generateBtn);
    assertNotNull(generateAllBtn);
    assertNotNull(cancelBtn);
  }

  @Test
  void generateBtn_isDisabledZonderExcelEnTemplate() throws Exception {
    AppState state = maakState();
    ContextTab tab = new ContextTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button generateBtn = zoekKnop(inhoud, "Genereren");
    assertTrue(generateBtn.isDisabled());
  }

  @Test
  void generateBtn_isEnabledMetExcelEnTemplate() throws Exception {
    AppState state = maakState();
    state.setExcelBestand("C:\\data.xlsx");
    state.setTemplateFile("C:\\tpl.vm");
    ContextTab tab = new ContextTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button generateBtn = zoekKnop(inhoud, "Genereren");
    assertFalse(generateBtn.isDisabled());
  }

  @Test
  void stateWijziging_updateVelden() throws Exception {
    AppState state = maakState();
    ContextTab tab = new ContextTab(state, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button generateBtn = zoekKnop(inhoud, "Genereren");
    assertTrue(generateBtn.isDisabled());

    onFxThread(() -> {
      state.setExcelBestand("C:\\data.xlsx");
      state.setTemplateFile("C:\\tpl.vm");
      return null;
    });
    assertFalse(generateBtn.isDisabled());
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
}
