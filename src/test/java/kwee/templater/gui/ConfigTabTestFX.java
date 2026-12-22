package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.AppState;
import kwee.templater.library.ConfigEntry;
import kwee.templater.main.UserSetting;

@ExtendWith(ApplicationExtension.class)
class ConfigTabTestFX {

  private AppState state;
  private VBox inhoud;
  private boolean opgeslagen;

  @Start
  void start(Stage stage) {
    UserSetting settings = Mockito.mock(UserSetting.class);
    state = new AppState(settings);
    ConfigTab tab = new ConfigTab(state, stage, () -> opgeslagen = true, null,
        null);
    inhoud = (VBox) tab.bouwInhoud();
    stage.setScene(new Scene(inhoud, 800, 600));
    stage.show();
  }

  @Test
  void addBtn_klik_voegtRijToe(FxRobot robot) {
    int voor = state.getRegels().size();
    robot.clickOn("#addBtn");
    assertEquals(voor + 1, state.getRegels().size());
  }

  @Test
  void templateDirField_typen_updateState(FxRobot robot) {
    TextField field = robot.lookup("#templateDirField")
        .queryAs(TextField.class);
    robot.clickOn(field).write("C:\\nieuwe-map");
    assertEquals("C:\\nieuwe-map", state.getTemplatesMap());
  }

  @Test
  void verwijderOntbrekendBox_klik_updateState(FxRobot robot) {
    CheckBox box = robot.lookup("#verwijderOntbrekendBox")
        .queryAs(CheckBox.class);
    robot.clickOn(box);
    assertTrue(state.isVerwijderOntbrekendeTemplates());
  }

  @Test
  void saveBtn_klik_roeptOnSaveAan(FxRobot robot) {
    opgeslagen = false;
    robot.clickOn("#saveBtn");
    assertTrue(opgeslagen);
  }

  @Test
  void removeBtn_klik_verwijdertGeselecteerdeRij(FxRobot robot) {
    ConfigEntry ce = new ConfigEntry("t.vm", "o.txt", true, false);
    robot.interact(() -> state.getRegels().add(ce));

    TableView<ConfigEntry> table = robot.lookup(".table-view")
        .queryAs(TableView.class);
    robot.interact(() -> table.getSelectionModel().select(ce));
    robot.clickOn("#removeBtn");

    assertFalse(state.getRegels().contains(ce));
  }

  @Test
  void defaultOutputBtn_klik_vultLegeOutputs(FxRobot robot) {
    ConfigEntry ce = new ConfigEntry("C:\\templates\\tpl.vm", "", true, false);
    robot.interact(() -> state.getRegels().add(ce));
    robot.clickOn("#defaultOutputBtn");
    assertEquals("tpl.txt", ce.getOutput());
  }
}