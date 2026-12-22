package kwee.templater.library;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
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
import jakarta.mail.Message;
import jakarta.mail.Store;

class MailMoverTest {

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

  private static Account maakAccount() {
    Account a = new Account();
    a.setEmail("u@x.com");
    a.setImapHost("imap.x.com");
    a.setPassword("pw");
    a.setSsl(true);
    return a;
  }

  @Test
  void moveMessages_geenFouteFolders_verwijdertTijdelijkeFolder()
      throws Exception {
    Account acc = maakAccount();
    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    Store store = mock(Store.class);
    Folder defaultFolder = mock(Folder.class);
    Folder tempFolder = mock(Folder.class);
    Folder wrong1 = mock(Folder.class);
    Folder wrong2 = mock(Folder.class);

    when(store.getDefaultFolder()).thenReturn(defaultFolder);
    when(defaultFolder.getName()).thenReturn("INBOX");
    when(store.getFolder("Tijdelijk")).thenReturn(tempFolder);
    when(tempFolder.exists()).thenReturn(true);
    when(store.getFolder("INBOX.INBOX")).thenReturn(wrong1);
    when(store.getFolder("INBOX/INBOX")).thenReturn(wrong2);
    when(wrong1.exists()).thenReturn(false);
    when(wrong2.exists()).thenReturn(false);

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailMover mover = new MailMover(excelLezer, true,
          GenerationListener.NONE);
      mover.moveMessages(acc, GenerationListener.NONE);

      verify(tempFolder).delete(true);
      verify(store).close();
    }
  }

  @Test
  void moveMessages_metBerichtenInFouteFolder_verplaatstNaarTijdelijk()
      throws Exception {
    Account acc = maakAccount();
    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    Store store = mock(Store.class);
    Folder defaultFolder = mock(Folder.class);
    Folder tempFolder = mock(Folder.class);
    Folder wrong1 = mock(Folder.class);
    Folder wrong2 = mock(Folder.class);
    Message msg1 = mock(Message.class);
    Message msg2 = mock(Message.class);

    when(store.getDefaultFolder()).thenReturn(defaultFolder);
    when(defaultFolder.getName()).thenReturn("INBOX");
    when(store.getFolder("Tijdelijk")).thenReturn(tempFolder);
    when(tempFolder.exists()).thenReturn(true);
    when(tempFolder.isOpen()).thenReturn(true); // <-- toegevoegd
    when(store.getFolder("INBOX.INBOX")).thenReturn(wrong1);
    when(store.getFolder("INBOX/INBOX")).thenReturn(wrong2);
    when(wrong1.exists()).thenReturn(true);
    when(wrong2.exists()).thenReturn(false);
    when(wrong1.isOpen()).thenReturn(true); // <-- toegevoegd
    when(wrong1.getMessageCount()).thenReturn(2);
    when(wrong1.getMessages()).thenReturn(new Message[] { msg1, msg2 });

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailMover mover = new MailMover(excelLezer, true,
          GenerationListener.NONE);
      mover.moveMessages(acc, GenerationListener.NONE);

      verify(tempFolder).appendMessages(any(Message[].class));
      verify(wrong1).setFlags(any(Message[].class), any(), anyBoolean());
      verify(wrong1).expunge();
      verify(wrong1).close(true);
      verify(tempFolder).close(false);
      verify(store).close();
    }
  }

  @Test
  void moveMessages_moveFalse_verplaatstNiets() throws Exception {
    Account acc = maakAccount();
    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    Store store = mock(Store.class);
    Folder defaultFolder = mock(Folder.class);
    Folder tempFolder = mock(Folder.class);
    Folder wrong1 = mock(Folder.class);
    Folder wrong2 = mock(Folder.class);
    Message msg = mock(Message.class);

    when(store.getDefaultFolder()).thenReturn(defaultFolder);
    when(defaultFolder.getName()).thenReturn("INBOX");
    when(store.getFolder("Tijdelijk")).thenReturn(tempFolder);
    when(tempFolder.exists()).thenReturn(true);
    when(store.getFolder("INBOX.INBOX")).thenReturn(wrong1);
    when(store.getFolder("INBOX/INBOX")).thenReturn(wrong2);
    when(wrong1.exists()).thenReturn(true);
    when(wrong2.exists()).thenReturn(false);
    when(wrong1.getMessageCount()).thenReturn(1);
    when(wrong1.getMessages()).thenReturn(new Message[] { msg });

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailMover mover = new MailMover(excelLezer, false,
          GenerationListener.NONE);
      mover.moveMessages(acc, GenerationListener.NONE);

      verify(tempFolder, never()).appendMessages(any(Message[].class));
      verify(wrong1, never()).setFlags(any(Message[].class), any(),
          anyBoolean());
      verify(wrong1, never()).expunge();
    }
  }

  @Test
  void moveMessages_tijdelijkeFolderBestaatNiet_wordtAangemaakt()
      throws Exception {
    Account acc = maakAccount();
    File excel = maakDummyExcel();
    ExcelLezer excelLezer = new ExcelLezer(excel);

    Store store = mock(Store.class);
    Folder defaultFolder = mock(Folder.class);
    Folder tempFolder = mock(Folder.class);
    Folder wrong1 = mock(Folder.class);
    Folder wrong2 = mock(Folder.class);

    when(store.getDefaultFolder()).thenReturn(defaultFolder);
    when(defaultFolder.getName()).thenReturn("INBOX");
    when(store.getFolder("Tijdelijk")).thenReturn(tempFolder);
    when(tempFolder.exists()).thenReturn(false);
    when(store.getFolder("INBOX.INBOX")).thenReturn(wrong1);
    when(store.getFolder("INBOX/INBOX")).thenReturn(wrong2);
    when(wrong1.exists()).thenReturn(false);
    when(wrong2.exists()).thenReturn(false);

    try (MockedStatic<MailStore> ms = mockStatic(MailStore.class)) {
      ms.when(() -> MailStore.getMailStore(any())).thenReturn(store);

      MailMover mover = new MailMover(excelLezer, true,
          GenerationListener.NONE);
      mover.moveMessages(acc, GenerationListener.NONE);

      verify(tempFolder).create(Folder.HOLDS_MESSAGES);
    }
  }
}