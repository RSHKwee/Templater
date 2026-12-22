package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import javafx.application.Platform;

import kwee.templater.library.AppState;
import kwee.templater.main.UserSetting;

class GuiLayoutTest {

  @TempDir
  Path tempDir;

  @BeforeAll
  static void initJavaFX() {
    try {
      Platform.startup(() -> {
      });
    } catch (IllegalStateException e) {
    }
  }

  @Test
  void laadTemplatesUitMap_voegtNieuweTemplatesToe() throws Exception {
    // Maak een templates-map met twee .vm-bestanden
    Path templatesDir = tempDir.resolve("templates");
    Files.createDirectories(templatesDir);
    Files.writeString(templatesDir.resolve("a.vm"),
        "#foreach($row in $rows)#end");
    Files.writeString(templatesDir.resolve("b.vm"), "Hallo");

    // Maak een AppState met de templates-map
    UserSetting settings = Mockito.mock(UserSetting.class);
    AppState state = new AppState(settings);
    state.setTemplatesMap(templatesDir.toString());

    // We kunnen GuiLayout niet direct instantiëren zonder Stage,
    // maar we kunnen de logica testen via een subclass of via reflectie.
    // Hier: gebruik reflectie om de private methode aan te roepen.
    GuiLayout layout = new GuiLayout();
    java.lang.reflect.Field stateField = GuiLayout.class
        .getDeclaredField("state");
    stateField.setAccessible(true);
    stateField.set(layout, state);

    java.lang.reflect.Method methode = GuiLayout.class
        .getDeclaredMethod("laadTemplatesUitMap");
    methode.setAccessible(true);
    methode.invoke(layout);

    assertEquals(2, state.getRegels().size());
  }

  @Test
  void laadTemplatesUitMap_legeMap_doetNiets() throws Exception {
    Path templatesDir = tempDir.resolve("leeg");
    Files.createDirectories(templatesDir);

    UserSetting settings = Mockito.mock(UserSetting.class);
    AppState state = new AppState(settings);
    state.setTemplatesMap(templatesDir.toString());

    GuiLayout layout = new GuiLayout();
    java.lang.reflect.Field stateField = GuiLayout.class
        .getDeclaredField("state");
    stateField.setAccessible(true);
    stateField.set(layout, state);

    java.lang.reflect.Method methode = GuiLayout.class
        .getDeclaredMethod("laadTemplatesUitMap");
    methode.setAccessible(true);
    methode.invoke(layout);

    assertTrue(state.getRegels().isEmpty());
  }
}
