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
import javafx.scene.control.ListView;
import kwee.templater.library.ConfigEntry;

class ListViewMenuButtonTest {

  @BeforeAll
  static void initJavaFX() {
    try {
      Platform.startup(() -> {});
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

  @Test
  void menuButton_bevatAlleItems() throws Exception {
    ListView<ConfigEntry> list = onFxThread(() -> {
      ListView<ConfigEntry> lv = new ListView<>();
      lv.getItems().add(new ConfigEntry("a.vm", "a.txt", true, false));
      lv.getItems().add(new ConfigEntry("b.vm", "b.txt", true, false));
      return lv;
    });
    ListViewMenuButton<ConfigEntry> mb = onFxThread(
        () -> new ListViewMenuButton<>(list, ConfigEntry::getName));
    assertEquals(2, mb.getItems().size());
  }

  @Test
  void selectie_werktViaMenuItem() throws Exception {
    ListView<ConfigEntry> list = onFxThread(() -> {
      ListView<ConfigEntry> lv = new ListView<>();
      lv.getItems().add(new ConfigEntry("a.vm", "a.txt", true, false));
      lv.getItems().add(new ConfigEntry("b.vm", "b.txt", true, false));
      return lv;
    });
    ListViewMenuButton<ConfigEntry> mb = onFxThread(
        () -> new ListViewMenuButton<>(list, ConfigEntry::getName));
    onFxThread(() -> {
      mb.getItems().get(1).fire();
      return null;
    });
    assertNotNull(mb.getSelectedItem());
    assertEquals("b.vm", mb.getSelectedItem().getTemplate());
  }

  @Test
  void legeListView_geeftLeegMenu() throws Exception {
    ListView<ConfigEntry> list = onFxThread(() -> new ListView<>());
    ListViewMenuButton<ConfigEntry> mb = onFxThread(
        () -> new ListViewMenuButton<>(list, ConfigEntry::getName));
    assertEquals(0, mb.getItems().size());
    assertNull(mb.getSelectedItem());
  }

  @Test
  void nieuweItems_wordenToegevoegdAanMenu() throws Exception {
    ListView<ConfigEntry> list = onFxThread(() -> new ListView<>());
    ListViewMenuButton<ConfigEntry> mb = onFxThread(
        () -> new ListViewMenuButton<>(list, ConfigEntry::getName));
    onFxThread(() -> {
      list.getItems().add(new ConfigEntry("c.vm", "c.txt", true, false));
      return null;
    });
    assertEquals(1, mb.getItems().size());
  }
}
