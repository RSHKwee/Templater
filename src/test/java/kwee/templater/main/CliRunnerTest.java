package kwee.templater.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import kwee.templater.library.GenerationService;

class CliRunnerTest {

  @TempDir
  Path tempDir;

  private File excel;
  private File template;
  private File output;

  @BeforeEach
  void setup() throws Exception {
    excel = tempDir.resolve("data.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(excel)) {
      Sheet s = wb.createSheet("Sheet1");
      Row h = s.createRow(0);
      h.createCell(0).setCellValue("Naam");
      Row r = s.createRow(1);
      r.createCell(0).setCellValue("Jan");
      wb.write(fos);
    }

    template = tempDir.resolve("tpl.vm").toFile();
    Files.writeString(template.toPath(), "Hallo $rows.get(0).Naam!\n");

    output = tempDir.resolve("out.txt").toFile();
  }

  @Test
  void run_metGeldigeBestanden_geeftExit0() {
    CliOptions opts = new CliOptions();
    opts.template = template;
    opts.excel = excel;
    opts.output = output;

    int exit = CliRunner.run(opts);

    assertEquals(0, exit);
    assertTrue(output.exists());
  }

  @Test
  void run_metOngeldigTemplate_geeftExit1() {
    CliOptions opts = new CliOptions();
    opts.template = tempDir.resolve("bestaat-niet.vm").toFile();
    opts.excel = excel;
    opts.output = output;

    int exit = CliRunner.run(opts);

    assertEquals(1, exit);
  }

  @Test
  void run_metOngeldigExcel_geeftExit1() {
    CliOptions opts = new CliOptions();
    opts.template = template;
    opts.excel = tempDir.resolve("bestaat-niet.xlsx").toFile();
    opts.output = output;

    int exit = CliRunner.run(opts);

    assertEquals(1, exit);
  }

  @Test
  void run_outputBestandWordtGeschreven() {
    CliOptions opts = new CliOptions();
    opts.template = template;
    opts.excel = excel;
    opts.output = output;

    CliRunner.run(opts);

    assertTrue(output.exists());
    assertTrue(output.length() > 0);
  }
}