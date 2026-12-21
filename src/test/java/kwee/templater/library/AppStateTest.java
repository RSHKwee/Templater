package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import kwee.templater.main.UserSetting;

class AppStateTest {

  @Test
  void laadtWaardenUitSettings() {
    UserSetting settings = mock(UserSetting.class);
    when(settings.get_ExcelFile()).thenReturn("e.xlsx");
    when(settings.get_TemplateFolder()).thenReturn("tpl");
    when(settings.get_OutputFolder()).thenReturn("out");
    when(settings.get_TemplateFile()).thenReturn("t.vm");
    when(settings.get_OutputFile()).thenReturn("o.txt");
    when(settings.isRemoveMissingTemplates()).thenReturn(true);

    AppState state = new AppState(settings);
    assertEquals("e.xlsx", state.getExcelBestand());
    assertEquals("tpl", state.getTemplatesMap());
    assertEquals("out", state.getOutputMap());
    assertEquals("t.vm", state.getTemplateFile());
    assertEquals("o.txt", state.getOutputFile());
    assertTrue(state.isVerwijderOntbrekendeTemplates());
  }

  @Test
  void setterSchrijftDoorNaarSettings() {
    UserSetting settings = mock(UserSetting.class);
    AppState state = new AppState(settings);

    state.setExcelBestand("nieuw.xlsx");
    state.setTemplatesMap("nieuwtpl");
    state.setOutputMap("nieuwout");
    state.setVerwijderOntbrekendeTemplates(true);

    verify(settings).set_ExcelFile("nieuw.xlsx");
    verify(settings).set_TemplateFolder("nieuwtpl");
    verify(settings).set_OutputFolder("nieuwout");
    verify(settings).set_RemoveMissingTemplates(true);
  }

  @Test
  void vanuitConfig_enNaarConfig_roundtrip() {
    UserSetting settings = mock(UserSetting.class);
    AppState state = new AppState(settings);

    AppConfig cfg = new AppConfig();
    cfg.setExcelBestand("x.xlsx");
    cfg.setTemplatesMap("tpl");
    cfg.setOutputMap("out");
    cfg.setTemplateFile("t.vm");
    cfg.setOutputFile("o.txt");
    cfg.setVerwijderOntbrekendeTemplates(true);

    state.vanuitConfig(cfg);
    AppConfig out = state.naarConfig();

    assertEquals("x.xlsx", out.getExcelBestand());
    assertEquals("tpl", out.getTemplatesMap());
    assertEquals("out", out.getOutputMap());
    assertEquals("t.vm", out.getTemplateFile());
    assertEquals("o.txt", out.getOutputFile());
    assertTrue(out.isVerwijderOntbrekendeTemplates());
  }

  @Test
  void vanuitConfig_null_doetNiets() {
    UserSetting settings = mock(UserSetting.class);
    AppState state = new AppState(settings);
    state.setExcelBestand("oorspronkelijk.xlsx");
    state.vanuitConfig(null);
    assertEquals("oorspronkelijk.xlsx", state.getExcelBestand());
  }
}