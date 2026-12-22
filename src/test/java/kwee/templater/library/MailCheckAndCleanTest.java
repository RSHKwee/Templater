package kwee.templater.library;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Path;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Store;

class MailCheckAndCleanTest {

  @TempDir
  Path tempDir;

  private File maakDummyExcel() throws Exception {
    File f = tempDir.resolve("dummy.xlsx").toFile();
    try (Workbook wb = new XSSFWorkbook();
        FileOutputStream fos = new FileOutputStream(f)) {
      Sheet s = wb.createSheet("Sheet1");
      Row h = s.createRow(0);
      h.createCell(0).setCellValue("RETRIEVERSERVER");
      h.createCell(1).setCellValue("RETRIEVERUSER");
      h.createCell(2).setCellValue("RETRIEVERPASSWORD");
      wb.write(fos);
    }
    return f;
  }

  private void stubAlleWrongFolders(Store store, Folder mainFolder,
      Folder andere1, Folder andere2) {
    try {
      when(store.getFolder("INBOX.INBOX")).thenReturn(mainFolder);
      when(store.getFolder("INBOX/INBOX")).thenReturn(andere1);
      when(store.getFolder("Tijdelijk")).thenReturn(andere2);
    } catch (MessagingException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
  }

  @Test
  void legeFouteFolder_wordtVerwijderd() throws Exception {
    Account acc = new Account();
    acc.setEmail("u@x.com");
    acc.setImapHost("imap.x.com");
    acc.setPassword("pw");

    Store store = mock(Store.class);
    Folder folder = mock(Folder.class);
    when(folder.exists()).thenReturn(true);
    when(folder.getMessageCount()).thenReturn(0);
    when(folder.isOpen()).thenReturn(false);

    Folder andere = mock(Folder.class);
    when(andere.exists()).thenReturn(false);

    stubAlleWrongFolders(store, folder, andere, andere);

    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);
    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailCheckAndClean cleaner = new MailCheckAndClean(excelLezer,
          GenerationListener.NONE);
      cleaner.checkAndCleanFolders(acc, GenerationListener.NONE);

      verify(folder).delete(true);
      verify(store).connect("imap.x.com", "u@x.com", "pw");
      verify(store).close();
    }
  }

  @Test
  void nietLegeFolder_wordtNietVerwijderd() throws Exception {
    Account acc = new Account();
    acc.setEmail("u@x.com");
    acc.setImapHost("imap.x.com");
    acc.setPassword("pw");

    Store store = mock(Store.class);
    Folder folder = mock(Folder.class);
    when(folder.exists()).thenReturn(true);
    when(folder.getMessageCount()).thenReturn(5);
    when(folder.isOpen()).thenReturn(true);

    Folder andere = mock(Folder.class);
    when(andere.exists()).thenReturn(false);

    stubAlleWrongFolders(store, folder, andere, andere);

    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailCheckAndClean cleaner = new MailCheckAndClean(excelLezer,
          GenerationListener.NONE);
      cleaner.checkAndCleanFolders(acc, GenerationListener.NONE);

      verify(folder, never()).delete(true);
    }
  }

  @Test
  void nietBestaandeFolder_wordtOvergeslagen() throws Exception {
    Account acc = new Account();
    acc.setEmail("u@x.com");
    acc.setImapHost("imap.x.com");
    acc.setPassword("pw");

    Store store = mock(Store.class);
    Folder folder = mock(Folder.class);
    when(folder.exists()).thenReturn(false);

    stubAlleWrongFolders(store, folder, folder, folder);

    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailCheckAndClean cleaner = new MailCheckAndClean(excelLezer,
          GenerationListener.NONE);
      cleaner.checkAndCleanFolders(acc, GenerationListener.NONE);

      verify(folder, never()).open(anyInt());
      verify(folder, never()).delete(true);
    }
  }
}