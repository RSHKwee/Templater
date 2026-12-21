package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExcelLezerTest {

  @TempDir
  Path tempDir;

  private File maakExcel(Map<String, String[]> sheets) throws Exception {
    File f = tempDir.resolve("test.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(f)) {
      for (Map.Entry<String, String[]> e : sheets.entrySet()) {
        Sheet sheet = wb.createSheet(e.getKey());
        String[] rijen = e.getValue();
        for (int i = 0; i < rijen.length; i++) {
          Row row = sheet.createRow(i);
          String[] cellen = rijen[i].split("\\|");
          for (int j = 0; j < cellen.length; j++) {
            row.createCell(j).setCellValue(cellen[j]);
          }
        }
      }
      wb.write(fos);
    }
    return f;
  }

  @Test
  void leestEersteSheetCorrect() throws Exception {
    File f = maakExcel(Map.of("Sheet1",
        new String[] { "Naam|Leeftijd", "Jan|30", "Piet|25" }));

    ExcelLezer lezer = new ExcelLezer(f);
    List<Map<String, String>> data = lezer.getExcelData();

    assertEquals(2, data.size());
    assertEquals("Jan", data.get(0).get("Naam"));
    assertEquals("30", data.get(0).get("Leeftijd"));
    assertEquals("Piet", data.get(1).get("Naam"));
    assertEquals("Sheet1", lezer.getFirstSheetName());
  }

  @Test
  void leestMeerdereSheets() throws Exception {
    File f = maakExcel(Map.of("Eerste", new String[] { "A|B", "1|2" }, "Tweede",
        new String[] { "X|Y", "3|4" }));

    ExcelLezer lezer = new ExcelLezer(f);
    assertEquals(2, lezer.getExcelWkbData().size());
    assertEquals(1, lezer.getExcelData("Tweede").size());
  }

  @Test
  void legeSheetZonderHeaders_gooitException() throws Exception {
    File f = tempDir.resolve("leeg.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(f)) {
      wb.createSheet("Leeg");
      wb.write(fos);
    }

    IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
        () -> new ExcelLezer(f));
    assertTrue(ex.getMessage().contains("geen headers"));
  }

  @Test
  void annulering_stoptMetCancelledException() throws Exception {
    File f = maakExcel(Map.of("Sheet1", new String[] { "A", "1", "2", "3" }));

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

    java.io.IOException ex = assertThrows(java.io.IOException.class,
        () -> new ExcelLezer(f, cancel));
    assertTrue(ex.getCause() instanceof CancelledException);
  }
}