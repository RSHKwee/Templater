package kwee.templater.gui;

import java.io.File;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import kwee.templater.library.AppState;
import kwee.templater.library.ConfigEntry;

public class ConfigTab {
  private final AppState state;
  private final Stage owner;
  private final Runnable onSave;
  private final Runnable onLoad;
  private final Runnable onTemplatesMapChanged;

  /**
   * Constructor
   * 
   * @param state
   * @param owner
   * @param onSave
   * @param onLoad
   * @param onTemplatesMapChanged
   */
  public ConfigTab(AppState state, Stage owner, Runnable onSave,
      Runnable onLoad, Runnable onTemplatesMapChanged) {
    this.state = state;
    this.owner = owner;
    this.onSave = onSave;
    this.onLoad = onLoad;
    this.onTemplatesMapChanged = onTemplatesMapChanged;
  }

  public Node bouwInhoud() {
    GridPane inputGrid = new GridPane();
    inputGrid.setHgap(10);
    inputGrid.setVgap(10);
    inputGrid.setPadding(new Insets(10));

    // Excel-bestand (gedeeld via bindBidirectional)
    TextField excelField = new TextField();
    excelField.textProperty().bindBidirectional(state.excelBestandProperty());

    Button excelBtn = new Button("...");
    excelBtn.setId("excelBtn");
    excelBtn.setOnAction(e -> {
      FileChooser fc = new FileChooser();
      if (!state.getExcelBestand().isBlank()) {
        File f = new File(state.getExcelBestand());
        if (f.getParentFile() != null) {
          fc.setInitialDirectory(f.getParentFile());
        }
      }
      fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
          "Excel bestanden", "*.xlsx", "*.xls"));
      File f = fc.showOpenDialog(owner);
      if (f != null) {
        state.setExcelBestand(f.getAbsolutePath());
      }
    });

    HBox excelBox = new HBox(5, excelField, excelBtn);
    HBox.setHgrow(excelField, Priority.ALWAYS);

    // Templates-map (al bindBidirectional)
    TextField templateDirField = new TextField();
    templateDirField.setId("templateDirField");
    templateDirField.textProperty()
        .bindBidirectional(state.templatesMapProperty());

    Button templateBtn = new Button("...");
    templateBtn.setId("templateBtn");
    templateBtn.setOnAction(e -> {
      DirectoryChooser dc = new DirectoryChooser();
      dc.setTitle("Kies templates map");
      if (!state.getTemplatesMap().isBlank()) {
        File d = new File(state.getTemplatesMap());
        if (d.isDirectory()) {
          dc.setInitialDirectory(d);
        }
      }
      File f = dc.showDialog(owner);
      if (f != null) {
        state.setTemplatesMap(f.getAbsolutePath());
        if (onTemplatesMapChanged != null) {
          onTemplatesMapChanged.run();
        }
      }
    });

    HBox templateBox = new HBox(5, templateDirField, templateBtn);
    HBox.setHgrow(templateDirField, Priority.ALWAYS);

    // Output-map (gedeeld)
    TextField outputDirField = new TextField();
    outputDirField.setId("outputDirField");
    outputDirField.textProperty().bindBidirectional(state.outputMapProperty());

    Button outputBtn = new Button("...");
    outputBtn.setId("outputBtn");
    outputBtn.setOnAction(e -> {
      DirectoryChooser dc = new DirectoryChooser();
      dc.setTitle("Kies output map");
      if (!state.getOutputMap().isBlank()) {
        File d = new File(state.getOutputMap());
        if (d.isDirectory()) {
          dc.setInitialDirectory(d);
        }
      }
      File f = dc.showDialog(owner);
      if (f != null) {
        state.setOutputMap(f.getAbsolutePath());
      }
    });

    HBox outputBox = new HBox(5, outputDirField, outputBtn);
    HBox.setHgrow(outputDirField, Priority.ALWAYS);

    inputGrid.add(new Label("Excel bestand:"), 0, 0);
    inputGrid.add(excelBox, 1, 0);
    inputGrid.add(new Label("Templates map:"), 0, 1);
    inputGrid.add(templateBox, 1, 1);
    inputGrid.add(new Label("Output map:"), 0, 2);
    inputGrid.add(outputBox, 1, 2);

    ColumnConstraints cc0 = new ColumnConstraints();
    ColumnConstraints cc1 = new ColumnConstraints();
    cc1.setHgrow(Priority.ALWAYS);
    inputGrid.getColumnConstraints().addAll(cc0, cc1);

    // === Tabel ===
    TableView<ConfigEntry> table = new TableView<>(state.getRegels());
    table.setEditable(true);
    table.setColumnResizePolicy(
        TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

    TableColumn<ConfigEntry, String> templateCol = new TableColumn<>(
        "Velocity template");
    templateCol.setId("templateCol");
    templateCol.setCellValueFactory(c -> c.getValue().templateProperty());
    templateCol.setCellFactory(col -> new TemplateCell(state::getTemplatesMap));
    templateCol
        .setOnEditCommit(ev -> ev.getRowValue().setTemplate(ev.getNewValue()));
    templateCol.setPrefWidth(400);

    TableColumn<ConfigEntry, String> outputCol = new TableColumn<>(
        "Output bestand");
    outputCol.setId("outputCol");
    outputCol.setCellValueFactory(c -> c.getValue().outputProperty());
    outputCol.setCellFactory(TextFieldTableCell.forTableColumn());
    outputCol
        .setOnEditCommit(ev -> ev.getRowValue().setOutput(ev.getNewValue()));
    outputCol.setPrefWidth(250);

    TableColumn<ConfigEntry, Boolean> singleCol1Bestand = new TableColumn<>(
        "Eén bestand");
    singleCol1Bestand.setId("singleCol1Bestand");
    singleCol1Bestand
        .setCellValueFactory(c -> c.getValue().eenBestandProperty());
    singleCol1Bestand
        .setCellFactory(CheckBoxTableCell.forTableColumn(singleCol1Bestand));
    singleCol1Bestand.setEditable(true);
    singleCol1Bestand.setPrefWidth(120);

    TableColumn<ConfigEntry, Boolean> singleColInJava = new TableColumn<>(
        "Java loop");
    singleColInJava.setId("singleColInJava");
    singleColInJava.setCellValueFactory(c -> c.getValue().loopInJavaProperty());
    singleColInJava
        .setCellFactory(CheckBoxTableCell.forTableColumn(singleColInJava));
    singleColInJava.setEditable(true);
    singleColInJava.setPrefWidth(120);

    table.getColumns().addAll(templateCol, outputCol, singleCol1Bestand,
        singleColInJava);

    state.getRegels().forEach(this::koppelAutoOutput);
    state.getRegels()
        .addListener((javafx.collections.ListChangeListener<ConfigEntry>) c -> {
          while (c.next()) {
            if (c.wasAdded()) {
              for (ConfigEntry ce : c.getAddedSubList()) {
                koppelAutoOutput(ce);
              }
            }
          }
        });

    Button addBtn = new Button("+ Rij toevoegen");
    addBtn.setId("addBtn");
    addBtn.setOnAction(
        e -> state.getRegels().add(new ConfigEntry("", "", true, false)));

    Button removeBtn = new Button("- Rij verwijderen");
    removeBtn.setId("removeBtn");
    removeBtn.setOnAction(e -> {
      ConfigEntry sel = table.getSelectionModel().getSelectedItem();
      if (sel != null) {
        state.getRegels().remove(sel);
      }
    });

    Button defaultOutputBtn = new Button("Output automatisch invullen");
    defaultOutputBtn.setId("defaultOutputBtn");
    defaultOutputBtn.setOnAction(e -> {
      for (ConfigEntry ce : state.getRegels()) {
        if (ce.getOutput() == null || ce.getOutput().isBlank()) {
          ce.setOutput(ConfigEntry.defaultOutputVoor(ce.getTemplate()));
        }
      }
    });

    Button herlaadBtn = new Button("Templates herladen");
    herlaadBtn.setId("herlaadBtn");
    herlaadBtn.setTooltip(new Tooltip(
        "Leest de templates-map opnieuw in (incl. submappen) en voegt nieuwe templates toe."));
    herlaadBtn.setOnAction(e -> {
      if (onTemplatesMapChanged != null) {
        onTemplatesMapChanged.run();
      }
    });

    CheckBox verwijderOntbrekendBox = new CheckBox(
        "Verwijder regels met ontbrekende bestanden");
    verwijderOntbrekendBox.setTooltip(new Tooltip(
        "Bij 'Templates herladen': regels verwijderen waarvan het template-bestand niet meer bestaat."));
    verwijderOntbrekendBox.selectedProperty()
        .bindBidirectional(state.verwijderOntbrekendeTemplatesProperty());
    verwijderOntbrekendBox.setId("verwijderOntbrekendBox");

    Button saveBtn = new Button("Configuratie opslaan...");
    saveBtn.setId("saveBtn");
    saveBtn.setOnAction(e -> {
      if (onSave != null) {
        onSave.run();
      }
    });

    Button loadBtn = new Button("Configuratie laden...");
    loadBtn.setId("loadBtn");
    loadBtn.setOnAction(e -> {
      if (onLoad != null) {
        onLoad.run();
      }
    });

    HBox tabelKnoppen = new HBox(10, addBtn, removeBtn, defaultOutputBtn,
        herlaadBtn, verwijderOntbrekendBox);
    tabelKnoppen.setPadding(new Insets(5, 0, 5, 0));

    HBox configKnoppen = new HBox(10, saveBtn, loadBtn);
    configKnoppen.setPadding(new Insets(5, 0, 5, 0));

    VBox root = new VBox(10, new Label("Instellingen en configuratie:"),
        inputGrid, new Separator(),
        new Label("Configuratie (template → output):"), tabelKnoppen,
        configKnoppen, table);
    root.setPadding(new Insets(10));
    VBox.setVgrow(table, Priority.ALWAYS);
    return root;
  }

  /**
   * Hulp method
   * 
   * @param ce Configuration entry
   */
  private void koppelAutoOutput(ConfigEntry ce) {
    ce.templateProperty().addListener((obs, oud, nieuw) -> {
      if ((ce.getOutput() == null || ce.getOutput().isBlank()) && nieuw != null
          && !nieuw.isBlank()) {
        ce.setOutput(ConfigEntry.defaultOutputVoor(nieuw));
      }
    });
  }
}