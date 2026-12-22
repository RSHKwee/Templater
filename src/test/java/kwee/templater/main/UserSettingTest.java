package kwee.templater.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.prefs.Preferences;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserSettingTest {

  @BeforeEach
  void setup() throws Exception {
    // Ruim de node op voordat de test start
    Preferences.userRoot().node(UserSetting.NodePrefName).removeNode();
  }

  @AfterEach
  void cleanup() throws Exception {
    Preferences.userRoot().node(UserSetting.NodePrefName).removeNode();
  }

  @Test
  void defaults_zijnCorrect() {
    UserSetting s = new UserSetting();
    assertFalse(s.is_toDisk());
    assertFalse(s.is_ConfirmOnExit());
    assertFalse(s.is_Append());
    assertEquals("nl", s.get_Language());
    assertEquals("Nimbus", s.get_LookAndFeel());
    assertEquals("", s.get_OutputFolder());
    assertEquals("", s.get_TemplateFolder());
    assertEquals("INFO", s.get_Level().toString());
    assertEquals("", s.get_LogDir());
    assertEquals("", s.get_TemplateFile());
    assertEquals("", s.get_ExcelFile());
    assertEquals("", s.get_OutputFile());
    assertTrue(s.isRemoveMissingTemplates());
    assertTrue(s.is_JavaLoopTemplate());
  }

  @Test
  void settersEnGetters_werken() {
    UserSetting s = new UserSetting();
    s.set_toDisk(true);
    s.set_ConfirmOnExit(true);
    s.set_Append(true);
    s.set_Language("en");
    s.set_LookAndFeel("Metal");
    s.set_OutputFolder("C:\\out");
    s.set_TemplateFolder("C:\\tpl");
    s.set_Level(java.util.logging.Level.FINE);
    s.set_LogDir("C:\\log");
    s.set_TemplateFile("C:\\tpl\\a.vm");
    s.set_ExcelFile("C:\\data.xlsx");
    s.set_OutputFile("C:\\out\\o.txt");
    s.set_RemoveMissingTemplates(false);
    s.set_JavaLoopTemplate(false);

    assertTrue(s.is_toDisk());
    assertTrue(s.is_ConfirmOnExit());
    assertTrue(s.is_Append());
    assertEquals("en", s.get_Language());
    assertEquals("Metal", s.get_LookAndFeel());
    assertEquals("C:\\out", s.get_OutputFolder());
    assertEquals("C:\\tpl", s.get_TemplateFolder());
    assertEquals("FINE", s.get_Level().toString());
    assertEquals("C:\\log", s.get_LogDir());
    assertEquals("C:\\tpl\\a.vm", s.get_TemplateFile());
    assertEquals("C:\\data.xlsx", s.get_ExcelFile());
    assertEquals("C:\\out\\o.txt", s.get_OutputFile());
    assertFalse(s.isRemoveMissingTemplates());
    assertFalse(s.is_JavaLoopTemplate());
  }

  @Test
  void saveEnHerladen_behoudtWaarden() {
    UserSetting s1 = new UserSetting();
    s1.set_TemplateFolder("C:\\tpl");
    s1.set_ExcelFile("C:\\data.xlsx");
    s1.set_OutputFile("C:\\out\\o.txt");
    s1.set_JavaLoopTemplate(false);
    s1.save();

    UserSetting s2 = new UserSetting();
    assertEquals("C:\\tpl", s2.get_TemplateFolder());
    assertEquals("C:\\data.xlsx", s2.get_ExcelFile());
    assertEquals("C:\\out\\o.txt", s2.get_OutputFile());
    assertFalse(s2.is_JavaLoopTemplate());
  }

  @Test
  void print_bevatAlleVelden() {
    UserSetting s = new UserSetting();
    String output = s.print();
    assertTrue(output.contains("User setting"));
    assertTrue(output.contains("TemplateFolder"));
    assertTrue(output.contains("ExcelFile"));
  }

  @Test
  void copy_maaktKopie() {
    UserSetting s1 = new UserSetting();
    s1.set_TemplateFolder("C:\\tpl");
    s1.set_ExcelFile("C:\\data.xlsx");
    UserSetting s2 = s1.copy();
    assertEquals("C:\\tpl", s2.get_TemplateFolder());
    assertEquals("C:\\data.xlsx", s2.get_ExcelFile());
  }
}
