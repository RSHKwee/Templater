package kwee.templater.library;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.List;

public class AppConfig {

  @JsonProperty("excelBestand")
  private String excelBestand = "";

  @JsonProperty("templatesMap")
  private String templatesMap = "";

  @JsonProperty("outputMap")
  private String outputMap = "";

  @JsonProperty("templateFile")
  private String templateFile = "";

  @JsonProperty("outputFile")
  private String outputFile = "";

  @JsonProperty("verwijderOntbrekendeTemplates")
  private boolean verwijderOntbrekendeTemplates = false;

  @JsonProperty("javaLoopTemplate")
  private boolean javaLoopTemplate = false;

  @JsonProperty("regels")
  private List<ConfigEntry> regels = new ArrayList<>();

  public String getExcelBestand() {
    return excelBestand;
  }

  public void setExcelBestand(String v) {
    this.excelBestand = v == null ? "" : v;
  }

  public String getTemplatesMap() {
    return templatesMap;
  }

  public void setTemplatesMap(String v) {
    this.templatesMap = v == null ? "" : v;
  }

  public String getOutputMap() {
    return outputMap;
  }

  public void setOutputMap(String v) {
    this.outputMap = v == null ? "" : v;
  }

  public String getTemplateFile() {
    return templateFile;
  }

  public void setTemplateFile(String v) {
    this.templateFile = v == null ? "" : v;
  }

  public String getOutputFile() {
    return outputFile;
  }

  public void setOutputFile(String v) {
    this.outputFile = v == null ? "" : v;
  }

  public boolean isVerwijderOntbrekendeTemplates() {
    return verwijderOntbrekendeTemplates;
  }

  public void setVerwijderOntbrekendeTemplates(boolean v) {
    this.verwijderOntbrekendeTemplates = v;
  }

  public boolean isjavaLoopTemplate() {
    return javaLoopTemplate;
  }

  public void setjavaLoopTemplate(boolean v) {
    this.javaLoopTemplate = v;
  }

  public List<ConfigEntry> getRegels() {
    return regels;
  }

  public void setRegels(List<ConfigEntry> v) {
    this.regels = v != null ? v : new ArrayList<>();
  }
}