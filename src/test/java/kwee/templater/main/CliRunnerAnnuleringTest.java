package kwee.templater.main;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import kwee.templater.library.CancelledException;
import kwee.templater.library.ExcelLezer;
import kwee.templater.library.GenerationListener;
import kwee.templater.library.GenerationService;

class CliRunnerAnnuleringTest {

  @TempDir
  Path tempDir;

  @Test
  void annulering_gooitCancelledException() throws Exception {
    // 1. Maak eerst het Excel-bestand aan
    File excel = tempDir.resolve("data.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(excel)) {
      Sheet s = wb.createSheet("Sheet1");
      Row h = s.createRow(0);
      h.createCell(0).setCellValue("Naam");
      Row r = s.createRow(1);
      r.createCell(0).setCellValue("Jan");
      wb.write(fos);
    }

    // 2. Maak daarna de ExcelLezer aan (bestand bestaat nu)
    ExcelLezer excelLezer = new ExcelLezer(excel);

    // 3. Maak template en output aan
    File template = tempDir.resolve("tpl.vm").toFile();
    Files.writeString(template.toPath(), "Hallo $rows.get(0).Naam!\n");
    File output = tempDir.resolve("out.txt").toFile();

    // 4. Annulerende listener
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

    // 5. Annulering moet CancelledException gooien
    assertThrows(CancelledException.class,
        () -> GenerationService.generate(template, excelLezer, output, cancel));
  }
}