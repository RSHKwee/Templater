package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GenerationServiceTest {

  @TempDir
  Path tempDir;

  private File excel;
  private File template;
  private ExcelLezer excelLezer;

  @BeforeEach
  void setup() throws Exception {
    excel = tempDir.resolve("data.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(excel)) {
      Sheet s = wb.createSheet("Sheet1");
      Row h = s.createRow(0);
      h.createCell(0).setCellValue("Naam");
      h.createCell(1).setCellValue("Prefix");
      h.createCell(2).setCellValue("Ext");
      String[][] rows = { { "Jan", "jan", "txt" }, { "Piet", "piet", "md" },
          { "Klaas", "klaas", "txt" } };
      for (int i = 0; i < rows.length; i++) {
        Row r = s.createRow(i + 1);
        r.createCell(0).setCellValue(rows[i][0]);
        r.createCell(1).setCellValue(rows[i][1]);
        r.createCell(2).setCellValue(rows[i][2]);
      }
      wb.write(fos);
    }

    template = tempDir.resolve("tpl.vm").toFile();
    Files.writeString(template.toPath(), "Hallo $row.Naam!\n");
    excelLezer = new ExcelLezer(excel);
  }

  @Test
  void generatePerRow_maaktBestandPerRij() throws Exception {
    GenerationService.PerRowOptions opts = new GenerationService.PerRowOptions(
        tempDir.resolve("out").toFile());
    opts.exposeRowNumber = false;

    List<File> files = GenerationService.generatePerRow(template, excelLezer,
        opts, GenerationListener.NONE);

    assertEquals(3, files.size());
    files.forEach(f -> assertTrue(f.exists()));
    Set<String> namen = files.stream().map(File::getName)
        .collect(Collectors.toSet());
    assertTrue(namen.containsAll(Set.of("jan.txt", "piet.md", "klaas.txt")));
  }

  @Test
  void generatePerRow_metRowNumberInNaam() throws Exception {
    GenerationService.PerRowOptions opts = new GenerationService.PerRowOptions(
        tempDir.resolve("out2").toFile());
    opts.exposeRowNumber = true;

    List<File> files = GenerationService.generatePerRow(template, excelLezer,
        opts, GenerationListener.NONE);

    Set<String> namen = files.stream().map(File::getName)
        .collect(Collectors.toSet());
    assertTrue(
        namen.containsAll(Set.of("jan_1.txt", "piet_2.md", "klaas_3.txt")));
  }

  @Test
  void generate_templateLoop_maaktEenBestand() throws Exception {
    File tplLoop = tempDir.resolve("loop.vm").toFile();
    Files.writeString(tplLoop.toPath(),
        "#foreach($row in $rows)$row.Naam\n#end");

    File out = tempDir.resolve("combined.txt").toFile();
    String result = GenerationService.generate(tplLoop, excelLezer, out,
        GenerationListener.NONE);

    assertTrue(out.exists());
    assertTrue(result.contains("Jan"));
    assertTrue(result.contains("Piet"));
    assertTrue(result.contains("Klaas"));
  }

  @Test
  void generateOneOrPerRow_zonderOpts_gebruiktTemplateLoop() throws Exception {
    File tplLoop = tempDir.resolve("loop.vm").toFile();
    Files.writeString(tplLoop.toPath(),
        "#foreach($row in $rows)$row.Naam;#end");
    File out = tempDir.resolve("out.txt").toFile();

    String result = GenerationService.generateOneOrPerRow(tplLoop, excelLezer,
        out, null, GenerationListener.NONE);
    assertTrue(result.contains("Jan"));
  }

  @Test
  void generateOneOrPerRow_metAllInOneFalse_maaktPerRijBestanden()
      throws Exception {
    GenerationService.PerRowOptions opts = new GenerationService.PerRowOptions(
        tempDir.resolve("out3").toFile());
    opts.allInOneFile = false;

    String result = GenerationService.generateOneOrPerRow(template, excelLezer,
        tempDir.resolve("dummy.txt").toFile(), opts, GenerationListener.NONE);
    assertTrue(result.contains("klaas"));
  }

  @Test
  void generateCombinedPerRow_maaktEenBestandMetBlokken() throws Exception {
    GenerationService.PerRowOptions opts = new GenerationService.PerRowOptions(
        tempDir.resolve("out4").toFile());
    File out = tempDir.resolve("combined2.txt").toFile();

    String result = GenerationService.generateCombinedPerRow(template,
        excelLezer, out, opts, GenerationListener.NONE);
    assertTrue(out.exists());
    assertTrue(result.contains("combined2.txt"));
//    assertTrue(result.contains("Hallo Piet!"));
//    assertTrue(result.contains("Hallo Klaas!"));
  }

  @Test
  void annulering_stoptGeneratie() throws Exception {
    GenerationListener cancel = new GenerationListener() {
      @Override
      public void status(String m) {
      }

      @Override
      public void progress(long d, long t) {
      }

      @Override
      public void log(String m) {
      }

      @Override
      public boolean isCancelled() {
        return true;
      }
    };
    GenerationService.PerRowOptions opts = new GenerationService.PerRowOptions(
        tempDir.resolve("out5").toFile());

    assertThrows(CancelledException.class, () -> GenerationService
        .generatePerRow(template, excelLezer, opts, cancel));
  }

  @Test
  void sanitizeFilename_verwijdertOngeldigeTekens() {
    assertEquals("a_b_c_d_e_f_g_h_i",
        GenerationService.sanitizeFilename("a/b:c*d?e\"f<g>h|i"));
    assertEquals("test", GenerationService.sanitizeFilename("  test  "));
    assertEquals("unnamed", GenerationService.sanitizeFilename("..."));
    assertEquals("", GenerationService.sanitizeFilename(null));
  }

}