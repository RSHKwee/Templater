package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.AppState;
import kwee.templater.library.ConfigEntry;
import kwee.templater.main.UserSetting;

@ExtendWith(ApplicationExtension.class)
class ContextTabTestFX {

  private AppState state;
  private VBox inhoud;

  @Start
  void start(Stage stage) {
    UserSetting settings = Mockito.mock(UserSetting.class);
    state = new AppState(settings);
    ContextTab tab = new ContextTab(state, stage, null);
    inhoud = (VBox) tab.bouwInhoud();
    stage.setScene(new Scene(inhoud, 800, 600));
    stage.show();
  }

  @Test
  void generateBtn_isDisabledZonderBestanden(FxRobot robot) {
    Button generateBtn = robot.lookup("Genereren").queryAs(Button.class);
    assertTrue(generateBtn.isDisabled());
  }

  @Test
  void generateBtn_wordtEnabledNaStateWijziging(FxRobot robot) {
    robot.interact(() -> {
      state.setExcelBestand("C:\\data.xlsx");
      state.setTemplateFile("C:\\tpl.vm");
    });
    Button generateBtn = robot.lookup("Genereren").queryAs(Button.class);
    assertFalse(generateBtn.isDisabled());
  }

  @Test
  void dropDown_selectie_updateState(FxRobot robot) {
    robot.interact(() -> {
      ConfigEntry ce = new ConfigEntry("C:\\tpl.vm", "out.txt", true, false);
      state.getRegels().add(ce);
    });
    // MenuButton openen en item selecteren
    robot.clickOn(".menu-button");
    robot.clickOn("tpl.vm");
    assertEquals("C:\\tpl.vm", state.getTemplateFile());
  }

  @Test
  void cancelButton_isDisabledBijStart(FxRobot robot) {
    Button cancelBtn = robot.lookup("Annuleer").queryAs(Button.class);
    assertTrue(cancelBtn.isDisabled());
  }
}