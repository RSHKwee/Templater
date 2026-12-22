package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.ConfigEntry;

@ExtendWith(ApplicationExtension.class)
class ListViewMenuButtonTestFX {

  private ListViewMenuButton<ConfigEntry> mb;
  private ConfigEntry item1;
  private ConfigEntry item2;

  @Start
  void start(Stage stage) {
    ListView<ConfigEntry> list = new ListView<>();
    item1 = new ConfigEntry("a.vm", "a.txt", true, false);
    item2 = new ConfigEntry("b.vm", "b.txt", true, false);
    list.getItems().addAll(item1, item2);

    mb = new ListViewMenuButton<>(list, ConfigEntry::getName);
    VBox root = new VBox(mb);
    stage.setScene(new Scene(root, 400, 300));
    stage.show();
  }

  @Test
  void menu_open_enSelecteerItem(FxRobot robot) {
    robot.clickOn(".menu-button");
    robot.clickOn("b.vm");
    assertNotNull(mb.getSelectedItem());
    assertEquals("b.vm", mb.getSelectedItem().getTemplate());
  }

  @Test
  void menu_bevatAlleItems(FxRobot robot) {
    robot.clickOn(".menu-button");
    assertNotNull(robot.lookup("a.vm"));
    assertNotNull(robot.lookup("b.vm"));
  }
}