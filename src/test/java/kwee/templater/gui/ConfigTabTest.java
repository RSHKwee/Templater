package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import kwee.templater.library.AppState;
import kwee.templater.library.ConfigEntry;
import kwee.templater.main.UserSetting;

class ConfigTabTest {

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
  void bouwInhoud_bevatAlleVelden() throws Exception {
    AppState state = maakState();
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    Node inhoud = onFxThread(tab::bouwInhoud);

    assertNotNull(inhoud);
    // Zoek de velden op id
    TextField templateDirField = (TextField) inhoud.lookup("#templateDirField");
    TextField outputDirField = (TextField) inhoud.lookup("#outputDirField");
    CheckBox verwijderBox = (CheckBox) inhoud.lookup("#verwijderOntbrekendBox");
    Button saveBtn = (Button) inhoud.lookup("#saveBtn");
    Button loadBtn = (Button) inhoud.lookup("#loadBtn");
    Button addBtn = (Button) inhoud.lookup("#addBtn");
    Button removeBtn = (Button) inhoud.lookup("#removeBtn");

    assertNotNull(templateDirField);
    assertNotNull(outputDirField);
    assertNotNull(verwijderBox);
    assertNotNull(saveBtn);
    assertNotNull(loadBtn);
    assertNotNull(addBtn);
    assertNotNull(removeBtn);
  }

  @Test
  void templateDirField_isBidirectionalMetState() throws Exception {
    AppState state = maakState();
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    TextField field = (TextField) inhoud.lookup("#templateDirField");

    onFxThread(() -> {
      field.setText("C:\\nieuwe-map");
      return null;
    });
    assertEquals("C:\\nieuwe-map", state.getTemplatesMap());
  }

  @Test
  void verwijderOntbrekendBox_isBidirectionalMetState() throws Exception {
    AppState state = maakState();
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    CheckBox box = (CheckBox) inhoud.lookup("#verwijderOntbrekendBox");

    onFxThread(() -> {
      box.setSelected(true);
      return null;
    });
    assertTrue(state.isVerwijderOntbrekendeTemplates());
  }

  @Test
  void addBtn_voegtRijToeAanState() throws Exception {
    AppState state = maakState();
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button addBtn = (Button) inhoud.lookup("#addBtn");

    int voor = state.getRegels().size();
    onFxThread(() -> {
      addBtn.fire();
      return null;
    });
    assertEquals(voor + 1, state.getRegels().size());
  }

  @Test
  void removeBtn_verwijdertGeselecteerdeRij() throws Exception {
    AppState state = maakState();
    ConfigEntry ce = new ConfigEntry("t.vm", "o.txt", true, false);
    state.getRegels().add(ce);
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    TableView<ConfigEntry> table = (TableView<ConfigEntry>) inhoud
        .lookup(".table-view");
    Button removeBtn = (Button) inhoud.lookup("#removeBtn");

    onFxThread(() -> {
      table.getSelectionModel().select(ce);
      removeBtn.fire();
      return null;
    });
    assertFalse(state.getRegels().contains(ce));
  }

  @Test
  void defaultOutputBtn_vultLegeOutputs() throws Exception {
    AppState state = maakState();
    ConfigEntry ce = new ConfigEntry("C:\\templates\\tpl.vm", "", true, false);
    state.getRegels().add(ce);
    ConfigTab tab = new ConfigTab(state, null, null, null, null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button defaultOutputBtn = (Button) inhoud.lookup("#defaultOutputBtn");

    onFxThread(() -> {
      defaultOutputBtn.fire();
      return null;
    });
    assertEquals("tpl.txt", ce.getOutput());
  }

  @Test
  void saveBtn_roeptOnSaveAan() throws Exception {
    AppState state = maakState();
    boolean[] opgeslagen = { false };
    ConfigTab tab = new ConfigTab(state, null, () -> opgeslagen[0] = true, null,
        null);
    VBox inhoud = (VBox) onFxThread(tab::bouwInhoud);
    Button saveBtn = (Button) inhoud.lookup("#saveBtn");

    onFxThread(() -> {
      saveBtn.fire();
      return null;
    });
    assertTrue(opgeslagen[0]);
  }
}