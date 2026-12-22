package kwee.templater.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import kwee.templater.library.ConfigEntry;

@ExtendWith(ApplicationExtension.class)
class TemplateCellTestFX {

  private TableView<ConfigEntry> table;
  private ConfigEntry entry;

  @Start
  void start(Stage stage) {
    entry = new ConfigEntry("C:\\templates\\tpl.vm", "out.txt", true, false);
    table = new TableView<>();
    table.getItems().add(entry);
    table.setEditable(true);

    TableColumn<ConfigEntry, String> col = new TableColumn<>("Template");
    col.setCellValueFactory(c -> c.getValue().templateProperty());
    col.setCellFactory(c -> new TemplateCell(() -> "C:\\templates"));
    table.getColumns().add(col);

    VBox root = new VBox(table);
    stage.setScene(new Scene(root, 600, 400));
    stage.show();
  }

  @Test
  void dubbelklik_bewerktTemplate(FxRobot robot) {
    // Dubbelklik op de cel om te bewerken
    robot.doubleClickOn("tpl.vm");
    // Zoek de TextField in de cel
    TextField tf = robot.lookup(".text-field").queryAs(TextField.class);
    assertNotNull(tf);
    // Typ nieuwe waarde en druk Enter
    robot.clickOn(tf).write("nieuw.vm");
    robot.press(javafx.scene.input.KeyCode.ENTER);
    // Controleer of het model is bijgewerkt
    assertEquals("nieuw.vm", entry.getTemplate());
  }

  @Test
  void relatievePadWeergave_inCel(FxRobot robot) {
    // De cel toont "tpl.vm" (relatief t.o.v. C:\templates)
    assertNotNull(robot.lookup("tpl.vm"));
  }
}