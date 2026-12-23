package kwee.templater.gui;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import kwee.templater.library.AccountMigrator;
import kwee.templater.library.AppState;
import kwee.templater.library.ConfigEntry;
import kwee.templater.library.ExcelLezer;
import kwee.templater.library.GenerationListener;
import kwee.templater.library.MailCheckAndClean;
import kwee.templater.library.MailMover;
import kwee.templater.library.TaskRunner;
import kwee.logger.MyLogger;

public class MailHandlingTab {
  private static final Logger LOGGER = MyLogger.getLogger();
  private String c_Subdir = "mail";

  private final AppState state;
  private final Stage owner;
  // private final Runnable onTemplatesMapChanged;
  private final TaskRunner runner = new TaskRunner();

  private final ListView<ConfigEntry> templateList;

  private Label outputLabel;
  private Button outputButton;
  private Label excelPath;
  private Button excelButton;
  private ExcelLezer m_excelLezer;

//  private Label statusLabel;
  private Button cancelButton;
//  private ProgressBar progressBar;

  //@formatter:off
  private final List<String> buttonTextList = new ArrayList<>(List.of(
      "Mail samenvatting",
      "Dovecot ACL's",
      "Mail accounts check",
      "Verplaats mailfolders voor accounts"));
  private final List<String> templatesList = new ArrayList<>(List.of(
      "imap-folder-tree.vm",
      "acl_dovecot.vm",
      "NoTemplate",
      "NoTemplate"));
  private  List<Label> statusLabelList = new ArrayList<>(List.of(
      new Label(), 
      new Label(), 
      new Label(),
      new Label()));    
  private List<ProgressBar> progressBarList = new ArrayList<>(List.of(
      new ProgressBar(), 
      new ProgressBar(), 
      new ProgressBar(),
      new ProgressBar()));
  
  //@formatter:on

  public MailHandlingTab(AppState state, Stage owner,
      Runnable onTemplatesMapChanged) {
    this.state = state;
    this.owner = owner;
//    this.onTemplatesMapChanged = onTemplatesMapChanged;
    this.templateList = new ListView<>(state.getRegels());
    if (!this.state.getExcelBestand().isEmpty()) {
      try {
        m_excelLezer = new ExcelLezer(new File(this.state.getExcelBestand()));
      } catch (IOException e) {
      }
    }
  }

  public Node bouwInhoud() {
    outputLabel = new Label();
    outputButton = new Button("Output directory");
    outputButton.setOnAction(e -> onOutputClicked(owner));

    Label excelLabel = new Label("Excel databron:");
    excelButton = new Button("Kies Excel bestand (.xlsx/.xls)");
    excelPath = new Label();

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
        } catch (IOException ef) {
        }
      }
    });

    // --- Reageren op gedeelde state ---
    state.excelBestandProperty()
        .addListener((o, oud, nieuw) -> updateExcel(nieuw));
    state.outputMapProperty()
        .addListener((o, oud, nieuw) -> updateOutput(nieuw));
    updateExcel(state.getExcelBestand());
    updateOutput(state.getOutputMap());

    VBox inputPane = new VBox(15, excelLabel, excelButton, excelPath,
        new Separator(), new HBox(15, outputButton, outputLabel));
    inputPane.setPadding(new Insets(15));

    GridPane buttonGrid = new GridPane();
    buttonGrid.setHgap(10);
    buttonGrid.setVgap(10);
    buttonGrid.setPadding(new Insets(10, 0, 0, 0));
    for (int i = 0; i < buttonTextList.size(); i++) {
      final int nr = i;
      Button b = new Button(buttonTextList.get(i));
      b.setMaxWidth(Double.MAX_VALUE);
      b.setPrefHeight(40);
      b.setOnAction(e -> startVerwerking(nr));
      buttonGrid.add(b, i % 5, i / 5);
    }
    for (int c = 0; c < 5; c++) {
      ColumnConstraints cc = new ColumnConstraints();
      cc.setHgrow(Priority.ALWAYS);
      cc.setFillWidth(true);
      buttonGrid.getColumnConstraints().add(cc);
    }

    statusLabelList.forEach(sl -> {
      sl.setText("Gereed.");
      sl.setMaxWidth(Double.MAX_VALUE);
      HBox.setHgrow(sl, Priority.ALWAYS);
    });
    progressBarList.forEach(ba -> {
      ba.setPrefWidth(200);
      ba.setVisible(false);
    });

    List<HBox> statusHRowlList = new ArrayList<HBox>();
    for (int i = 0; i < statusLabelList.size(); i++) {
      statusLabelList.get(i).setText(buttonTextList.get(i) + " ");
      HBox statRow = new HBox(10, statusLabelList.get(i),
          progressBarList.get(i));
      statusHRowlList.add(statRow);
    }
    VBox statusVRows = new VBox(10);
    statusVRows.getChildren().setAll(statusHRowlList);

    cancelButton = new Button("Annuleer");
    cancelButton.setDisable(true);
    cancelButton.setOnAction(e -> runner.annuleer());

    /*
 * @formatter:off
    statusLabel = new Label("Gereed.");
    statusLabel.setMaxWidth(Double.MAX_VALUE);
    HBox.setHgrow(statusLabel, Priority.ALWAYS);
    progressBar = new ProgressBar(0);
    progressBar.setPrefWidth(200);
    cancelButton = new Button("Annuleer");
    cancelButton.setDisable(true);
    cancelButton.setOnAction(e -> runner.annuleer());
    HBox statusRow = new HBox(10, statusLabel, progressBar, cancelButton);
    VBox root = new VBox(10, inputPane, buttonGrid, statusRow);
   @formatter:on
 */
    VBox root = new VBox(10, inputPane, buttonGrid, statusVRows, cancelButton);
    root.setPadding(new Insets(10));
    return root;
  }

  private void updateExcel(String pad) {
    boolean leeg = pad == null || pad.isBlank();
    excelPath.setText(leeg ? "Geen bestand gekozen" : pad);
    outputButton.setDisable(leeg);
  }

  private void updateOutput(String pad) {
    boolean leeg = pad == null || pad.isBlank();
    outputLabel.setText("Output directory: " + (leeg ? "(niet gekozen)" : pad));
  }

  private void onOutputClicked(Stage primaryStage) {
    DirectoryChooser saver = new DirectoryChooser();
    String huidig = state.getOutputMap();
    if (huidig != null && !huidig.isBlank()) {
      File dir = new File(huidig);
      if (dir.isDirectory()) {
        saver.setInitialDirectory(dir);
      }
    }
    File outputDir = saver.showDialog(primaryStage);
    if (outputDir == null) {
      return;
    }
    state.setOutputMap(outputDir.getAbsolutePath()); // → UserSetting.save()
  }

  // --- Verwerking (ongewijzigd t.o.v. origineel) ---
  private void startVerwerking(int nummer) {
    if (!valideer()) {
      return;
    }

    final File excelFile = new File(state.getExcelBestand());
    final File outputRoot = new File(state.getOutputMap(), c_Subdir);
    final String templatesMap = state.getTemplatesMap();
    final List<ConfigEntry> regels = new ArrayList<>(state.getRegels());
    if (m_excelLezer == null) {
      try {
        m_excelLezer = new ExcelLezer(excelFile);
      } catch (IOException e) {
      }
    }

    runner.start(buttonTextList.get(nummer), listener -> {
      try {
        return verwerk(nummer, regels, m_excelLezer, outputRoot, templatesMap,
            listener);
      } catch (Exception e) {
        e.printStackTrace();
      }
      return templatesMap;
    }, new TaskRunner.Ui() {
      @Override
      public void start() {
        statusLabelList.get(nummer).setText(
            "Verwerking " + buttonTextList.get(nummer) + " gestart...");
        progressBarList.get(nummer).setVisible(true);
        progressBarList.get(nummer).setProgress(0);
        cancelButton.setDisable(false);
        zetKnoppenDisabled(true);
      }

      @Override
      public void status(String message) {
        if (message != null) {
          statusLabelList.get(nummer)
              .setText(buttonTextList.get(nummer) + " " + message);
        }
      }

      @Override
      public void progress(long done, long total) {
        progressBarList.get(nummer)
            .setProgress(total > 0 ? (double) done / total
                : ProgressBar.INDETERMINATE_PROGRESS);
      }

      @Override
      public void klaar(String resultaat) {
        statusLabelList.get(nummer)
            .setText("Verwerking " + buttonTextList.get(nummer) + " gereed.");
        progressBarList.get(nummer).setProgress(1.0);
        progressBarList.get(nummer).setVisible(false);
        LOGGER.log(Level.INFO, resultaat);
      }

      @Override
      public void fout(Throwable ex) {
        statusLabelList.get(nummer)
            .setText("Verwerking " + buttonTextList.get(nummer) + " mislukt.");
        LOGGER.log(Level.SEVERE, "Verwerking mislukt", ex);
      }

      @Override
      public void geannuleerd() {
        statusLabelList.get(nummer).setText(
            "Verwerking " + buttonTextList.get(nummer) + " geannuleerd.");
        progressBarList.get(nummer).setVisible(false);
        progressBarList.get(nummer).setProgress(0);
      }

      @Override
      public void finish() {
        cancelButton.setDisable(true);
        zetKnoppenDisabled(false);
        progressBarList.get(nummer).setVisible(false);
        progressBarList.get(nummer).setProgress(0);
      }
    });
  }

  private String verwerk(int nummer, List<ConfigEntry> regels,
      ExcelLezer excelFile, File outputRoot, String templatesMap,
      GenerationListener listener) throws Exception {
    switch (nummer) {
    case 0:
      return verwerkMailSamenvatting(regels, excelFile, outputRoot,
          templatesMap, listener, templatesList.get(nummer));
    case 1:
      return verwerkDovecotACLs(regels, excelFile, outputRoot, templatesMap,
          listener, templatesList.get(nummer));
    case 2:
      return verwerkMailAccountsCheck(regels, excelFile, outputRoot,
          templatesMap, listener, templatesList.get(nummer));
    case 3:
      return verwerkVerplaatsMailFolders4Accounts(regels, excelFile, outputRoot,
          templatesMap, listener, templatesList.get(nummer));
    default:
      throw new IllegalArgumentException("Onbekende taak: " + nummer);
    }
  }

  private String verwerkMailSamenvatting(List<ConfigEntry> regels,
      ExcelLezer excelLezer, File outputRoot, String templatesMap,
      GenerationListener listener, String template) {
    try {
      new AccountMigrator(excelLezer, listener).generateAccountFile(
          templatesMap, template, outputRoot.getAbsolutePath(), "summary.tree",
          false, listener);
    } catch (Exception e) {
      LOGGER.log(Level.INFO,
          "Fout bij genereren: " + template + ": " + e.getMessage());
    }
    listener.progress(0, 0);
    return "verwerkMailSamenvatting";
  }

  private String verwerkDovecotACLs(List<ConfigEntry> regels,
      ExcelLezer excelFile, File outputRoot, String templatesMap,
      GenerationListener listener, String template) {
    try {

      new AccountMigrator(excelFile, listener).generateAccountFile(templatesMap,
          template, outputRoot.getAbsolutePath(), "doveAdmAcl.sh", true,
          listener);
    } catch (Exception e) {
      LOGGER.log(Level.INFO,
          "Fout bij genereren: " + template + ": " + e.getMessage());
    }
    listener.progress(0, 0);
    return "verwerkDovecotACLs";
  }

  private String verwerkMailAccountsCheck(List<ConfigEntry> regels,
      ExcelLezer excelFile, File outputRoot, String templatesMap,
      GenerationListener listener, String template) {
    try {
      new MailCheckAndClean(excelFile).checkPorviders();
    } catch (Exception e) {
      LOGGER.log(Level.INFO, "Fout bij MailCheckAndClean: " + e.getMessage());
    }
    listener.progress(0, 0);
    return "verwerkMailAccountsCheck";
  }

  private String verwerkVerplaatsMailFolders4Accounts(List<ConfigEntry> regels,
      ExcelLezer excelFile, File outputRoot, String templatesMap,
      GenerationListener listener, String template) {
    try {
      new MailMover(excelFile, false).checkPorviders();
    } catch (Exception e) {
      LOGGER.log(Level.INFO, "Fout bij MailMover: " + e.getMessage());
    }
    listener.progress(0, 0);
    return "verwerkVerplaatsMailFolders4Accounts";
  }

  private boolean valideer() {
    if (state.getExcelBestand().isBlank()) {
      toonFout("Selecteer eerst een Excel bestand (tab Configuratie).");
      return false;
    }
    if (state.getTemplatesMap().isBlank()) {
      toonFout("Selecteer eerst de templates map (tab Configuratie).");
      return false;
    }
    if (state.getOutputMap().isBlank()) {
      toonFout("Selecteer eerst de output map (tab Configuratie).");
      return false;
    }
    if (state.getRegels().isEmpty()) {
      toonFout("Voeg minimaal één configuratieregel toe (tab Configuratie).");
      return false;
    }
    return true;
  }

  private void zetKnoppenDisabled(boolean disabled) {
    /* optioneel */ }

  private void toonFout(String msg) {
    Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
    a.setHeaderText(null);
    a.showAndWait();
  }

  public void ververs() {
    templateList.refresh();
  }
}