package kwee.templater.gui;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import kwee.logger.MyLogger;
import kwee.templater.library.AppState;
import kwee.templater.library.CancelledException;
import kwee.templater.library.ConfigEntry;
import kwee.templater.library.ExcelLezer;
import kwee.templater.library.GenerationListener;
import kwee.templater.library.GenerationService;
import kwee.templater.library.TaskRunner;
import kwee.templater.library.GenerationService.PerRowOptions;

/**
 * Context Tab opbouwen en bedraden.
 */
public class ContextTab {
  private static final Logger LOGGER = MyLogger.getLogger();

  private final AppState state; // gedeelde state
  private final Stage owner;
  private final ListView<ConfigEntry> templateList;
  private final TaskRunner runner = new TaskRunner();

  private Label statusLabel;
  private CheckBox checkIn1BestandBox;
  private Label outputLabel;
  private Label outputPathLabel;
  private Label templatePath;
  private Label excelPath;
  private CheckBox checkLoopJava;

  private Button generateButton;
  private Button generateAllButton;
  private Button outputButton;
  private Button cancelButton;
  private ProgressBar progressBar;

  private ExcelLezer m_excelLezer = null;

  /**
   * Constructor
   * 
   * @param state
   * @param owner
   * @param onTemplatesMapChanged
   */
  public ContextTab(AppState state, Stage owner,
      Runnable onTemplatesMapChanged) {
    this.state = state; // GEEN eigen new AppState() meer
    this.owner = owner;
    this.templateList = new ListView<>(state.getRegels());
    if (!this.state.getExcelBestand().isEmpty()) {
      try {
        m_excelLezer = new ExcelLezer(new File(this.state.getExcelBestand()));
      } catch (IOException e) {
      }
    }
  }

  public Node bouwInhoud() {
    checkIn1BestandBox = new CheckBox("In één bestand?");
    checkIn1BestandBox.setId("checkIn1BestandBox");
    checkIn1BestandBox.setSelected(true);

    Label templateLabel = new Label("Template bestand:");
    Button templateButton = new Button("Kies template (.vm/.txt)");
    templateButton.setId("templateButton");
    templatePath = new Label();

    checkLoopJava = new CheckBox("Loop in Java?");
    checkLoopJava.setId("checkLoopJava");
    checkLoopJava.setSelected(false);
    checkLoopJava.setVisible(true);

    Label excelLabel = new Label("Excel databron:");
    Button excelButton = new Button("Kies Excel bestand (.xlsx/.xls)");
    excelButton.setId("excelButton");
    excelPath = new Label();

    outputLabel = new Label();
    outputButton = new Button("Uitvoer bestand");
    outputButton.setId("outputButton");
    outputButton.setDisable(true);
    outputPathLabel = new Label("Dirirectory: " + state.getOutputMap());

    generateButton = new Button("Genereren");
    generateButton.setDisable(true);
    generateButton.setId("generateButton");

    generateAllButton = new Button("Alles genereren");
    generateAllButton.setId("generateAllButton");
    generateAllButton.setDisable(true);

    cancelButton = new Button("Annuleer");
    cancelButton.setId("cancelButton");
    cancelButton.setDisable(true);
    cancelButton.setOnAction(e -> runner.annuleer());

    statusLabel = new Label("Gereed.");
    statusLabel.setMaxWidth(Double.MAX_VALUE);
    HBox.setHgrow(statusLabel, Priority.ALWAYS);

    progressBar = new ProgressBar(0);
    progressBar.setPrefWidth(200);
    HBox statusRow = new HBox(10, statusLabel, progressBar);

    // Button actions
    excelButton.setOnAction(e -> {
      FileChooser fc = new FileChooser();
      String huidig = state.getExcelBestand();
      if (huidig != null && !huidig.isBlank()) {
        File f = new File(huidig);
        if (f.getParentFile() != null) {
          fc.setInitialDirectory(f.getParentFile());
        }
      }
      fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
          "Excel bestanden", "*.xlsx", "*.xls"));
      File selected = fc.showOpenDialog(owner);
      if (selected != null) {
        try {
          m_excelLezer = new ExcelLezer(selected);
          state.setExcelBestand(selected.getAbsolutePath()); // →
                                                             // UserSetting.save()
        } catch (Exception e2) {
          LOGGER.log(Level.INFO, selected + ", bestaat niet.");
        }
      }
    });

    templateButton.setOnAction(e -> {
      FileChooser fc = new FileChooser();
      String huidig = state.getTemplateFile();
      if (huidig != null && !huidig.isBlank()) {
        File f = new File(huidig);
        if (f.getParentFile() != null) {
          fc.setInitialDirectory(f.getParentFile());
        }
      }
      fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
          "Velocity templates", "*.vm", "*.txt", "*.*"));
      File selected = fc.showOpenDialog(owner);
      if (selected != null) {
        state.setTemplateFile(selected.getAbsolutePath());
      }
    });

    ListViewMenuButton<ConfigEntry> dropDown = new ListViewMenuButton<>(
        templateList, ConfigEntry::getName);
    dropDown.selectedItemProperty().addListener((obs, oud, nieuw) -> {
      if (nieuw != null) {
        state.setTemplateFile(nieuw.getTemplate());
        state.setOutputFile(nieuw.getOutput());
        checkIn1BestandBox.setSelected(nieuw.isEenBestand());
      }
    });

    generateAllButton.setOnAction(e -> onGenerateAllClicked());
    generateButton.setOnAction(e -> onGenerateClicked());
    outputButton.setOnAction(e -> onOutputClicked(owner));

    // --- Reageren op gedeelde state ---
    state.excelBestandProperty().addListener((o, oud, nieuw) -> updateVelden());
    state.templateFileProperty().addListener((o, oud, nieuw) -> updateVelden());
    state.outputFileProperty().addListener((o, oud, nieuw) -> updateVelden());
    state.outputMapProperty().addListener((o, oud, nieuw) -> updateVelden());
    updateVelden();

    //@formatter:off
    VBox outputFields = new VBox(15, outputLabel, outputPathLabel);
    VBox content = new VBox(
      15, excelLabel, excelButton, excelPath, templateLabel, 
      new HBox(15, templateButton, dropDown, checkLoopJava), 
      templatePath, new Separator(),
      new HBox(15, outputButton, outputFields),
      new HBox(15, generateAllButton, generateButton, checkIn1BestandBox, cancelButton),
      statusRow);
    //@formatter:on

    content.setPadding(new Insets(15));
    return content;
  }

  // Private functions
  private void updateVelden() {
    String excel = state.getExcelBestand();
    boolean heeftExcel = excel != null && !excel.isBlank();
    if (heeftExcel) {
      try {
        m_excelLezer = new ExcelLezer(excel);
        excelPath.setText(excel);
      } catch (IOException e) {
        excelPath.setText("Geen/ongeldig bestand gekozen");
      }
    } else {
      excelPath.setText("Geen bestand gekozen");
    }
    String tmpl = state.getTemplateFile();
    boolean heeftTmpl = tmpl != null && !tmpl.isBlank();
    templatePath.setText(heeftTmpl ? tmpl : "Geen bestand gekozen");

    String out = state.getOutputFile();
    boolean heeftOut = out != null && !out.isBlank();
    outputLabel.setText("Bestand     : " + (heeftOut ? out : "(niet gekozen)"));

    outputPathLabel.setText("Dirirectory : " + state.getOutputMap());

    boolean klaarVoorGenereer = heeftExcel && heeftTmpl;
    generateButton.setDisable(!klaarVoorGenereer);
    outputButton.setDisable(!klaarVoorGenereer);
    generateAllButton.setDisable(!heeftExcel);
  }

  private void onOutputClicked(Stage primaryStage) {
    FileChooser saver = new FileChooser();
    String huidig = state.getOutputFile();
    if (huidig != null && !huidig.isBlank()) {
      File f = new File(huidig);
      if (f.getParentFile() != null) {
        saver.setInitialDirectory(f.getParentFile());
      }
      saver.setInitialFileName(f.getName());
    }
    saver.getExtensionFilters()
        .add(new FileChooser.ExtensionFilter("Tekstbestand", "*.txt", "*.*"));
    File outputFile = saver.showSaveDialog(primaryStage);
    if (outputFile == null) {
      return;
    }
    state.setOutputFile(outputFile.getAbsolutePath());
    state.setOutputMap(outputFile.getParentFile().getAbsolutePath());
  }

  // --- Generatie ---
  private void onGenerateClicked() {
    if (state.getTemplateFile().isBlank()
        || state.getExcelBestand().isBlank()) {
      LOGGER.log(Level.WARNING, "Eerst template én Excel bestand kiezen!");
      return;
    }
    startTaak("Genereer", listener -> {
      try {
        return genereerEnkel(listener);
      } catch (Exception e) {
        e.printStackTrace();
      }
      return null;
    });
  }

  private void onGenerateAllClicked() {
    if (state.getExcelBestand().isBlank()) {
      LOGGER.log(Level.WARNING, "Eerst Excel bestand kiezen!");
      return;
    }
    startTaak("Genereer alles", listener -> {
      try {
        return genereerAlles(listener);
      } catch (Exception e) {
        e.printStackTrace();
      }
      return null;
    });
  }

  private void startTaak(String naam,
      java.util.function.Function<GenerationListener, String> werk) {
    runner.start(naam, werk, new TaskRunner.Ui() {
      @Override
      public void start() {
        generateAllButton.setDisable(true);
        generateButton.setDisable(true);
        cancelButton.setDisable(false);
        progressBar.setProgress(0);
      }

      @Override
      public void status(String message) {
        if (message != null) {
          statusLabel.setText(message);
        }
      }

      @Override
      public void progress(long done, long total) {
        progressBar.setProgress(total > 0 ? (double) done / total
            : ProgressBar.INDETERMINATE_PROGRESS);
      }

      @Override
      public void klaar(String resultaat) {
        statusLabel.setText("✅ Klaar.");
        progressBar.setProgress(1.0);
        LOGGER.log(Level.INFO, "Klaar. "
            + (resultaat != null ? resultaat.length() : 0) + " tekens");
      }

      @Override
      public void fout(Throwable ex) {
        statusLabel.setText("❌ Fout.");
        progressBar.setProgress(0);
        String msg = (ex != null) ? ex.getMessage() : "onbekend";
        LOGGER.log(Level.SEVERE, "Fout bij genereren: " + msg, ex);
        showAlert("Fout bij genereren", msg);
      }

      @Override
      public void geannuleerd() {
        statusLabel.setText("⏹️ Geannuleerd.");
        progressBar.setProgress(0);
      }

      @Override
      public void finish() {
        updateVelden();
        cancelButton.setDisable(true);
        progressBar.setProgress(0);
      }
    });
  }

  private String genereerEnkel(GenerationListener listener) throws Exception {
    File templateFile = new File(state.getTemplateFile());
    File excelFile = new File(state.getExcelBestand());
    if (checkIn1BestandBox.isSelected()) {
      File outputFile = new File(state.getOutputFile());
      if (checkLoopJava.isSelected()) {
        return GenerationService.generate(templateFile, m_excelLezer,
            outputFile, listener);
      } else {
        return GenerationService.generateCombinedPerRow(templateFile,
            m_excelLezer, outputFile, null, listener);
      }
    }
    File outputRoot = new File(state.getOutputMap());
    PerRowOptions opts = bouwPerRowOptions(outputRoot);
    return GenerationService
        .generatePerRow(templateFile, m_excelLezer, opts, listener).toString();
  }

  private String genereerAlles(GenerationListener listener) throws Exception {
    File excelFile = new File(state.getExcelBestand());
    File outputRoot = new File(state.getOutputMap());
    int totaal = templateList.getItems().size();
    int klaar = 0;
    StringBuilder samenvatting = new StringBuilder();

    for (ConfigEntry entry : templateList.getItems()) {
      if (listener.isCancelled()) {
        break;
      }
      File templateFile = new File(entry.getTemplate());
      try {
        if (entry.isLoopInJava()) {
          // Loop in Java
          if (entry.isEenBestand()) {
            File l_outputFile = new File(outputRoot, entry.getOutput());
            PerRowOptions opts = bouwPerRowOptions(outputRoot);
            opts.allInOneFile = true;
            String result = GenerationService.generateCombinedPerRow(
                templateFile, m_excelLezer, l_outputFile, opts, listener);
            samenvatting.append(entry.getOutput()).append(": ")
                .append(result.length()).append(" tekens\n");
          } else {

          }
        } else {
          // Loop in Template
          if (entry.isEenBestand()) {
            File l_outputFile = new File(outputRoot, entry.getOutput());
            String result = GenerationService.generate(templateFile,
                m_excelLezer, l_outputFile, listener);
            samenvatting.append(entry.getOutput()).append(": ")
                .append(result.length()).append(" tekens\n");
          } else {
            PerRowOptions opts = bouwPerRowOptions(outputRoot);
            int files = GenerationService
                .generatePerRow(templateFile, m_excelLezer, opts, listener)
                .size();
            samenvatting.append(entry.getOutput()).append(": ").append(files)
                .append(" bestand(en)\n");
          }
        }
      } catch (CancelledException e) {
        break;
      } catch (Exception e) {
        samenvatting.append(entry.getOutput()).append(": FOUT — ")
            .append(e.getMessage()).append("\n");
        LOGGER.log(Level.WARNING,
            "Fout bij " + entry.getTemplate() + ": " + e.getMessage(), e);
      }
      klaar++;
      listener.progress(klaar, totaal);
    }
    return samenvatting.toString();
  }

  private PerRowOptions bouwPerRowOptions(File outputRoot) {
    PerRowOptions opts = new PerRowOptions(outputRoot);
    opts.subdirColumn = "Subdir";
    opts.prefixColumn = "Prefix";
    opts.extColumn = "NoExtensie";
    opts.defaultExt = "html";
    opts.allowEmptyExtension = true;
    opts.exposeRowNumber = false;
    return opts;
  }

  /**
   * Show allert
   * 
   * @param title
   * @param content
   */
  private void showAlert(String title, String content) {
    Alert alert = new Alert(Alert.AlertType.ERROR);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(content);
    alert.showAndWait();
  }
}