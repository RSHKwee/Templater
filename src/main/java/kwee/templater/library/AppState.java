package kwee.templater.library;

import javafx.animation.PauseTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.util.Duration;
import kwee.templater.main.UserSetting;

/**
 * Enige UI-bron van waarheid. Synchroniseert automatisch naar UserSetting
 * (persistentie) bij elke wijziging — met een korte debounce zodat niet elk
 * toetsaanslag in een TextField een disk-write veroorzaakt.
 */
public class AppState {

  private static final Duration SAVE_DEBOUNCE = Duration.millis(400);

  private final StringProperty excelBestand = new SimpleStringProperty("");
  private final StringProperty templatesMap = new SimpleStringProperty("");
  private final StringProperty outputMap = new SimpleStringProperty("");
  private final StringProperty templateFile = new SimpleStringProperty("");
  private final StringProperty outputFile = new SimpleStringProperty("");
  private final BooleanProperty verwijderOntbrekendeTemplates = new SimpleBooleanProperty(
      false);
  private final BooleanProperty javaLoopTemplate = new SimpleBooleanProperty(
      false);

  private final ObservableList<ConfigEntry> regels = FXCollections
      .observableArrayList();

  private final UserSetting settings;
  private final PauseTransition saveDebounce = new PauseTransition(
      SAVE_DEBOUNCE);

  public AppState(UserSetting settings) {
    this.settings = settings;
    laadVanuitSettings();
    koppelPersistentie();

    saveDebounce.setOnFinished(e -> {
      if (this.settings != null) {
        this.settings.save();
      }
    });
  }

  /** Vul de properties met de waarden uit UserSetting (bij startup). */
  private void laadVanuitSettings() {
    if (settings == null) {
      return;
    }
    excelBestand.set(nulVeilig(settings.get_ExcelFile()));
    templatesMap.set(nulVeilig(settings.get_TemplateFolder()));
    outputMap.set(nulVeilig(settings.get_OutputFolder()));
    templateFile.set(nulVeilig(settings.get_TemplateFile()));
    outputFile.set(nulVeilig(settings.get_OutputFile()));
    verwijderOntbrekendeTemplates.set(settings.isRemoveMissingTemplates());
    javaLoopTemplate.set(isJavaLoopTemplate());
  }

  /**
   * Schrijf elke property-wijziging door naar UserSetting + (debounced) save().
   */
  private void koppelPersistentie() {
    excelBestand.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_ExcelFile(nulVeilig(nieuw));
      planSave();
    });
    templatesMap.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_TemplateFolder(nulVeilig(nieuw));
      planSave();
    });
    outputMap.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_OutputFolder(nulVeilig(nieuw));
      planSave();
    });
    templateFile.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_TemplateFile(nulVeilig(nieuw));
      planSave();
    });
    outputFile.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_OutputFile(nulVeilig(nieuw));
      planSave();
    });
    verwijderOntbrekendeTemplates.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_RemoveMissingTemplates(nieuw);
      planSave();
    });
    javaLoopTemplate.addListener((o, oud, nieuw) -> {
      if (settings == null) {
        return;
      }
      settings.set_JavaLoopTemplate(nieuw);
      planSave();
    });
  }

  /** Herstart de debounce-timer; save() volgt na SAVE_DEBOUNCE stilte. */
  private void planSave() {
    saveDebounce.playFromStart();
  }

  /** Forceer direct opslaan (bijv. bij afsluiten van de app). */
  public void flush() {
    if (saveDebounce != null) {
      saveDebounce.stop();
    }
    if (settings != null) {
      settings.save();
    }
  }

  private static String nulVeilig(String s) {
    return s == null ? "" : s;
  }

  // --- Properties ---
  public StringProperty excelBestandProperty() {
    return excelBestand;
  }

  public StringProperty templatesMapProperty() {
    return templatesMap;
  }

  public StringProperty outputMapProperty() {
    return outputMap;
  }

  public StringProperty templateFileProperty() {
    return templateFile;
  }

  public StringProperty outputFileProperty() {
    return outputFile;
  }

  public BooleanProperty verwijderOntbrekendeTemplatesProperty() {
    return verwijderOntbrekendeTemplates;
  }

  public BooleanProperty javaLoopTemplateProperty() {
    return javaLoopTemplate;
  }

  // --- Dunne get/set wrappers ---
  public String getExcelBestand() {
    return excelBestand.get();
  }

  public void setExcelBestand(String v) {
    excelBestand.set(nulVeilig(v));
  }

  public String getTemplatesMap() {
    return templatesMap.get();
  }

  public void setTemplatesMap(String v) {
    templatesMap.set(nulVeilig(v));
  }

  public String getOutputMap() {
    return outputMap.get();
  }

  public void setOutputMap(String v) {
    outputMap.set(nulVeilig(v));
  }

  public String getTemplateFile() {
    return templateFile.get();
  }

  public void setTemplateFile(String v) {
    templateFile.set(nulVeilig(v));
  }

  public String getOutputFile() {
    return outputFile.get();
  }

  public void setOutputFile(String v) {
    outputFile.set(nulVeilig(v));
  }

  public boolean isVerwijderOntbrekendeTemplates() {
    return verwijderOntbrekendeTemplates.get();
  }

  public void setVerwijderOntbrekendeTemplates(boolean v) {
    verwijderOntbrekendeTemplates.set(v);
  }

  public boolean isJavaLoopTemplate() {
    return javaLoopTemplate.get();
  }

  public void setJavaLoopTemplate(boolean v) {
    javaLoopTemplate.set(v);
  }

  public ObservableList<ConfigEntry> getRegels() {
    return regels;
  }

  // --- Config (json) laden/opslaan ---
  public void vanuitConfig(AppConfig cfg) {
    if (cfg == null) {
      return;
    }
    setTemplatesMap(cfg.getTemplatesMap());
    setOutputMap(cfg.getOutputMap());
    setExcelBestand(cfg.getExcelBestand());
    // Als AppConfig ook templateFile/outputFile heeft, neem die mee:
    if (cfg.getTemplateFile() != null) {
      setTemplateFile(cfg.getTemplateFile());
    }
    if (cfg.getOutputFile() != null) {
      setOutputFile(cfg.getOutputFile());
    }
    setVerwijderOntbrekendeTemplates(cfg.isVerwijderOntbrekendeTemplates());
    setJavaLoopTemplate(cfg.isjavaLoopTemplate());
    regels.setAll(cfg.getRegels());
  }

  public AppConfig naarConfig() {
    AppConfig cfg = new AppConfig();
    cfg.setTemplatesMap(getTemplatesMap());
    cfg.setOutputMap(getOutputMap());
    cfg.setExcelBestand(getExcelBestand());
    cfg.setTemplateFile(getTemplateFile());
    cfg.setOutputFile(getOutputFile());
    cfg.setRegels(new java.util.ArrayList<>(regels));
    cfg.setVerwijderOntbrekendeTemplates(isVerwijderOntbrekendeTemplates());
    cfg.setjavaLoopTemplate(isJavaLoopTemplate());
    return cfg;
  }
}