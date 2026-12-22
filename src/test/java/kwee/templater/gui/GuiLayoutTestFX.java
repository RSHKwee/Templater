package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.AppState;
import kwee.templater.main.UserSetting;

@ExtendWith(ApplicationExtension.class)
class GuiLayoutTestFX {

  @TempDir
  Path tempDir;

  private AppState state;
  private GuiLayout layout;

  @Start
  void start(Stage stage) {
    UserSetting settings = Mockito.mock(UserSetting.class);
    state = new AppState(settings);
    layout = new GuiLayout();
    // Injecteer state via reflectie
    try {
      var field = GuiLayout.class.getDeclaredField("state");
      field.setAccessible(true);
      field.set(layout, state);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
    VBox root = new VBox();
    stage.setScene(new Scene(root, 400, 300));
    stage.show();
  }

  @Test
  void laadTemplatesUitMap_voegtTemplatesToe(FxRobot robot) throws Exception {
    Path templatesDir = tempDir.resolve("templates");
    Files.createDirectories(templatesDir);
    Files.writeString(templatesDir.resolve("a.vm"), "#foreach($row in $rows)#end");
    Files.writeString(templatesDir.resolve("b.vm"), "Hallo");

    state.setTemplatesMap(templatesDir.toString());

    // Roep private methode aan via reflectie
    var methode = GuiLayout.class.getDeclaredMethod("laadTemplatesUitMap");
    methode.setAccessible(true);
    robot.interact(() -> {
      try {
        methode.invoke(layout);
      } catch (Exception e) {
        throw new RuntimeException(e);
      }
    });

    assertEquals(2, state.getRegels().size());
  }

  @Test
  void laadTemplatesUitMap_legeMap_doetNiets(FxRobot robot) throws Exception {
    Path templatesDir = tempDir.resolve("leeg");
    Files.createDirectories(templatesDir);
    state.setTemplatesMap(templatesDir.toString());

    var methode = GuiLayout.class.getDeclaredMethod("laadTemplatesUitMap");
    methode.setAccessible(true);
    robot.interact(() -> {
      try {
        methode.invoke(layout);
      } catch (Exception e) {
        throw new RuntimeException(e);
      }
    });

    assertTrue(state.getRegels().isEmpty());
  }
}