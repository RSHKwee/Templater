package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigServiceTest {

  @TempDir
  Path tempDir;

  @Test
  void saveEnLoad_roundtrip() throws Exception {
    AppConfig cfg = new AppConfig();
    cfg.setExcelBestand("excel.xlsx");
    cfg.setTemplatesMap("tpl");
    cfg.setOutputMap("out");
    cfg.setTemplateFile("t.vm");
    cfg.setOutputFile("o.txt");
    cfg.setVerwijderOntbrekendeTemplates(true);
    cfg.setjavaLoopTemplate(true);
    cfg.setRegels(List.of(new ConfigEntry("a.vm", "a.txt", true, false),
        new ConfigEntry("b.vm", "b.txt", false, true)));

    File file = tempDir.resolve("config.json").toFile();
    ConfigService.save(cfg, file);

    AppConfig loaded = ConfigService.load(file);
    assertEquals("excel.xlsx", loaded.getExcelBestand());
    assertEquals("tpl", loaded.getTemplatesMap());
    assertEquals("out", loaded.getOutputMap());
    assertEquals("t.vm", loaded.getTemplateFile());
    assertEquals("o.txt", loaded.getOutputFile());
    assertTrue(loaded.isVerwijderOntbrekendeTemplates());
    assertTrue(loaded.isjavaLoopTemplate());
    assertEquals(2, loaded.getRegels().size());
    assertEquals("a.vm", loaded.getRegels().get(0).getTemplate());
    assertTrue(loaded.getRegels().get(1).isLoopInJava());
  }

  @Test
  void load_nietBestaandBestand_gooitException() {
    File missing = tempDir.resolve("missing.json").toFile();
    assertThrows(Exception.class, () -> ConfigService.load(missing));
  }
}