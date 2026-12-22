package kwee.templater.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliOptionsTest {

  @TempDir
  Path tempDir;

  private File maakBestand(String naam) throws Exception {
    Path p = tempDir.resolve(naam);
    Files.writeString(p, "x");
    return p.toFile();
  }

  @Test
  void positioneleArgumenten_wordenCorrectGeparsed() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    CliOptions o = CliOptions.parse(new String[] {
        tpl.getAbsolutePath(), xls.getAbsolutePath(), out.getAbsolutePath() });

    assertEquals(tpl, o.template);
    assertEquals(xls, o.excel);
    assertEquals(out, o.output);
  }

  @Test
  void namedOptions_wordenCorrectGeparsed() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    CliOptions o = CliOptions.parse(new String[] {
        "--template", tpl.getAbsolutePath(),
        "--excel", xls.getAbsolutePath(),
        "--output", out.getAbsolutePath() });

    assertEquals(tpl, o.template);
    assertEquals(xls, o.excel);
    assertEquals(out, o.output);
  }

  @Test
  void mixVanPositioneelEnNamed_werkt() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    CliOptions o = CliOptions.parse(new String[] {
        tpl.getAbsolutePath(),
        "--excel", xls.getAbsolutePath(),
        "--output", out.getAbsolutePath() });

    assertEquals(tpl, o.template);
    assertEquals(xls, o.excel);
    assertEquals(out, o.output);
  }

  @Test
  void ontbrekendeVerplichteOpties_gooitException() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");

    IllegalArgumentException ex = assertThrows(
        IllegalArgumentException.class,
        () -> CliOptions.parse(new String[] {
            tpl.getAbsolutePath(), xls.getAbsolutePath() }));
    assertTrue(ex.getMessage().contains("verplicht"));
  }

  @Test
  void nietBestaandTemplate_gooitException() throws Exception {
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    IllegalArgumentException ex = assertThrows(
        IllegalArgumentException.class,
        () -> CliOptions.parse(new String[] {
            tempDir.resolve("bestaat-niet.vm").toString(),
            xls.getAbsolutePath(),
            out.getAbsolutePath() }));
    assertTrue(ex.getMessage().contains("Template bestand niet gevonden"));
  }

  @Test
  void nietBestaandExcel_gooitException() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File out = tempDir.resolve("out.txt").toFile();

    IllegalArgumentException ex = assertThrows(
        IllegalArgumentException.class,
        () -> CliOptions.parse(new String[] {
            tpl.getAbsolutePath(),
            tempDir.resolve("bestaat-niet.xlsx").toString(),
            out.getAbsolutePath() }));
    assertTrue(ex.getMessage().contains("Excel bestand niet gevonden"));
  }

  @Test
  void onbekendeOptie_gooitException() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    assertThrows(IllegalArgumentException.class,
        () -> CliOptions.parse(new String[] {
            "--onbekend", "x",
            tpl.getAbsolutePath(),
            xls.getAbsolutePath(),
            out.getAbsolutePath() }));
  }

  @Test
  void teVeelPositioneleArgumenten_gooitException() throws Exception {
    File tpl = maakBestand("tpl.vm");
    File xls = maakBestand("data.xlsx");
    File out = tempDir.resolve("out.txt").toFile();

    assertThrows(IllegalArgumentException.class,
        () -> CliOptions.parse(new String[] {
            tpl.getAbsolutePath(), xls.getAbsolutePath(),
            out.getAbsolutePath(), "extra" }));
  }
}
