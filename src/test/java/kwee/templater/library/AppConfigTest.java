package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AppConfigTest {

  @Test
  void defaults_zijnLeeg() {
    AppConfig c = new AppConfig();
    assertEquals("", c.getExcelBestand());
    assertEquals("", c.getTemplatesMap());
    assertEquals("", c.getOutputMap());
    assertEquals("", c.getTemplateFile());
    assertEquals("", c.getOutputFile());
    assertFalse(c.isVerwijderOntbrekendeTemplates());
    assertFalse(c.isjavaLoopTemplate());
    assertTrue(c.getRegels().isEmpty());
  }

  @Test
  void setters_nullWordtLeeg() {
    AppConfig c = new AppConfig();
    c.setExcelBestand(null);
    c.setTemplatesMap(null);
    c.setOutputMap(null);
    c.setTemplateFile(null);
    c.setOutputFile(null);
    c.setRegels(null);

    assertEquals("", c.getExcelBestand());
    assertEquals("", c.getTemplatesMap());
    assertEquals("", c.getOutputMap());
    assertEquals("", c.getTemplateFile());
    assertEquals("", c.getOutputFile());
    assertTrue(c.getRegels().isEmpty());
  }

  @Test
  void setters_zettenWaarden() {
    AppConfig c = new AppConfig();
    c.setExcelBestand("x.xlsx");
    c.setTemplatesMap("tpl");
    c.setOutputMap("out");
    c.setTemplateFile("a.vm");
    c.setOutputFile("b.txt");
    c.setVerwijderOntbrekendeTemplates(true);
    c.setjavaLoopTemplate(true);
    c.setRegels(List.of(new ConfigEntry("t.vm", "o.txt", true, false)));

    assertEquals("x.xlsx", c.getExcelBestand());
    assertTrue(c.isVerwijderOntbrekendeTemplates());
    assertTrue(c.isjavaLoopTemplate());
    assertEquals(1, c.getRegels().size());
  }
}