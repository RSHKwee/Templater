package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.AppState;
import kwee.templater.main.UserSetting;

@ExtendWith(ApplicationExtension.class)
class MailHandlingTabTestFX {

  private AppState state;
  private VBox inhoud;

  @Start
  void start(Stage stage) {
    UserSetting settings = Mockito.mock(UserSetting.class);
    state = new AppState(settings);
    MailHandlingTab tab = new MailHandlingTab(state, stage, null);
    inhoud = (VBox) tab.bouwInhoud();
    stage.setScene(new Scene(inhoud, 800, 600));
    stage.show();
  }

  @Test
  void verwerkingsknoppen_zijnAanwezig(FxRobot robot) {
    assertNotNull(robot.lookup("Mail samenvatting").queryAs(Button.class));
    assertNotNull(robot.lookup("Dovecot ACL's").queryAs(Button.class));
    assertNotNull(robot.lookup("Mail accounts check").queryAs(Button.class));
    assertNotNull(robot.lookup("Verplaats mailfolders voor accounts")
        .queryAs(Button.class));
  }

  @Test
  void excelPathLabel_updateNaStateWijziging(FxRobot robot) {
    Label label = robot.lookup("Geen bestand gekozen").queryAs(Label.class);
    assertNotNull(label);

    robot.interact(() -> state.setExcelBestand("C:\\data.xlsx"));
    WaitForAsyncUtils.waitForFxEvents();

    Label nieuwLabel = robot.lookup("C:\\data.xlsx").queryAs(Label.class);
    assertNotNull(nieuwLabel);
  }

  @Test
  void cancelButton_isDisabledBijStart(FxRobot robot) {
    Button cancelBtn = robot.lookup("Annuleer").queryAs(Button.class);
    assertTrue(cancelBtn.isDisabled());
  }
}