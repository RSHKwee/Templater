package kwee.templater.library;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Store;
import kwee.logger.MyLogger;

/**
 * Controleert op foutief geneste folders en verwijdert lege exemplaren.
 */
public class MailCheckAndClean {
  private static final Logger LOGGER = MyLogger.getLogger();

  private static final String[] WRONG_FOLDERS = { "INBOX.INBOX", "INBOX/INBOX",
      "Tijdelijk" };

  private final List<Account> accounts;

  public MailCheckAndClean(ExcelLezer excelFile) throws IOException {
    GenerationListener listener = GenerationListener.NONE;
    this.accounts = new Accounts(excelFile, listener).readAccountsFromExcel();
  }

  public MailCheckAndClean(ExcelLezer excelFile, GenerationListener listener)
      throws IOException {
    this.accounts = new Accounts(excelFile, listener).readAccountsFromExcel();
  }

  public MailCheckAndClean(String absolutePath) throws IOException {
    GenerationListener listener = GenerationListener.NONE;
    ExcelLezer excelLezer = new ExcelLezer(absolutePath);
    this.accounts = new Accounts(excelLezer, listener).readAccountsFromExcel();
  }

  public MailCheckAndClean(List<Account> accounts) {
    this.accounts = accounts != null ? accounts : new ArrayList<>();
  }

  /**
   * Verwerkt alle accounts. Fouten per account worden aan de listener gemeld;
   * de verwerking gaat door met het volgende account.
   */
  public void checkPorviders(GenerationListener listener) {
    if (listener == null) {
      listener = GenerationListener.NONE;
    }
    long total = Math.max(1, accounts.size());
    long done = 0;
    for (Account account : accounts) {
      if (listener.isCancelled()) {
        listener.status("⏹️ Geannuleerd.");
        return;
      }
      listener.status("\nCheck: " + account.getEmail());
      try {
        checkAndCleanFolders(account, listener);
      } catch (MessagingException | IOException e) {
        listener.log("Fout bij " + account.getEmail() + ": " + e.getMessage());
      }
      done++;
      listener.progress(done, total);
    }
  }

  /** Backwards-compatible overload. */
  public void checkPorviders() {
    checkPorviders(GenerationListener.NONE);
  }

  /**
   * Controleert en verwijdert lege foute folders voor één account.
   *
   * @throws MessagingException bij IMAP-problemen
   * @throws IOException        als de listener annuleert
   */
  public void checkAndCleanFolders(Account account, GenerationListener listener)
      throws MessagingException, IOException {
    if (listener == null) {
      listener = GenerationListener.NONE;
    }

    Store store = null;
    try {
      store = MailStore.getMailStore(account);
      store.connect(account.getImapHost(), account.getEmail(),
          account.getPassword());

      for (String folderName : WRONG_FOLDERS) {
        if (listener.isCancelled()) {
          throw new IOException(new CancelledException());
        }
        Folder folder = store.getFolder(folderName);
        if (!folder.exists()) {
          continue;
        }

        int count;
        boolean opened = false;
        try {
          folder.open(Folder.READ_WRITE);
          opened = true;
          count = folder.getMessageCount();
        } finally {
          if (opened && folder.isOpen()) {
            folder.close(false);
          }
        }

        if (count == 0) {
          listener.status("Verwijder lege folder: " + folderName);
          folder.delete(true);
        } else {
          listener.status("WAARSCHUWING: " + folderName + " bevat nog " + count
              + " berichten!");
        }
      }
    } finally {
      if (store != null) {
        try {
          store.close();
        } catch (MessagingException e) {
          listener.log("Waarschuwing: kon store niet sluiten voor "
              + account.getEmail() + ": " + e.getMessage());
        }
      }
    }
  }

  /** Backwards-compatible overload. */
  public void checkAndCleanFolders(Account account) {
    try {
      checkAndCleanFolders(account, GenerationListener.NONE);
    } catch (MessagingException | IOException e) {
      LOGGER.log(Level.INFO,
          "Fout bij " + account.getEmail() + ": " + e.getMessage());
    }
  }
}