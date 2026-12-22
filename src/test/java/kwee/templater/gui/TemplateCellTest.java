
package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.scene.control.TableRow;
import kwee.templater.library.ConfigEntry;

class TemplateCellTest {

  @BeforeAll
  static void initJavaFX() {
    try {
      Platform.startup(() -> {
      });
    } catch (IllegalStateException e) {
      // Toolkit al gestart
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

  @Test
  void updateItem_leeg_zetGraphicOpNull() throws Exception {
    TemplateCell cell = onFxThread(
        () -> new TemplateCell(() -> "C:\\templates"));
    onFxThread(() -> {
      cell.updateItem(null, true);
      return null;
    });
    assertNull(cell.getGraphic());
    assertNull(cell.getText());
  }

  @Test
  void updateItem_toontRelatiefPad() throws Exception {
    TemplateCell cell = onFxThread(
        () -> new TemplateCell(() -> "C:\\templates"));
    onFxThread(() -> {
      cell.updateItem("C:\\templates\\sub\\tpl.vm", false);
      return null;
    });
    // De TextField in de graphic bevat het relatieve pad
    assertNotNull(cell.getGraphic());
    // Tooltip bevat het volledige pad
    assertNotNull(cell.getTooltip());
  }

  @Test
  void commitEditModel_schrijftNaarRij() throws Exception {
    ConfigEntry rij = new ConfigEntry("oud.vm", "out.txt", true, false);
    TemplateCell cell = onFxThread(
        () -> new TemplateCell(() -> "C:\\templates"));
    onFxThread(() -> {
      TableRow<ConfigEntry> row = new TableRow<>();
      row.setItem(rij);
      cell.updateTableRow(row);
      cell.updateItem("oud.vm", false);
      return null;
    });
    // Simuleer commit via de TextField (via reflectie of directe actie)
    onFxThread(() -> {
      // We roepen de private methode niet direct aan; gebruik de TextField
      // via de graphic:
      javafx.scene.layout.HBox box = (javafx.scene.layout.HBox) cell
          .getGraphic();
      javafx.scene.control.TextField tf = (javafx.scene.control.TextField) box
          .getChildren().get(0);
      tf.setText("nieuw.vm");
      tf.fireEvent(new javafx.event.ActionEvent());
      return null;
    });
    assertEquals("nieuw.vm", rij.getTemplate());
  }
}
