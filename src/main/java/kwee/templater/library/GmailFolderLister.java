package kwee.templater.library;

import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Store;
import kwee.logger.MyLogger;

/**
 * Debug-tool: lijst alle IMAP-folders van een account.
 *
 * <p>
 * <b>Verwijder hardcoded credentials vóór productiegebruik.</b> Gebruik
 * command-line args of environment variables.
 * </p>
 */
public class GmailFolderLister {
  private static final Logger LOGGER = MyLogger.getLogger();

  public static void listFolders(String host, String username, String password,
      int port) throws MessagingException {

    Properties props = new Properties();
    props.put("mail.imap.host", host);
    props.put("mail.imap.port", String.valueOf(port));
    props.put("mail.imap.ssl.enable", "true");
    props.put("mail.imap.auth", "true");
    props.put("mail.imap.starttls.enable", "true");
    props.put("mail.store.protocol", "imaps");

    Session session = Session.getInstance(props);
    session.setDebug(false);

    Store store = null;
    try {
      store = session.getStore("imaps");
      store.connect(host, port, username, password);

      Folder defaultFolder = store.getDefaultFolder();
      LOGGER.log(Level.INFO, "Standaardmap: " + defaultFolder.getName());

      Folder[] folders = defaultFolder.list("*");
      LOGGER.log(Level.INFO, "Alle beschikbare mappen:");
      printFolders(folders, 0);

      // Speciale Gmail-mappen (alleen als ze bestaan)
      Folder gmailRoot = store.getFolder("[Gmail]");
      if (gmailRoot.exists()) {
        LOGGER.log(Level.INFO, "Speciale Gmail-mappen:");
        for (Folder folder : gmailRoot.list()) {
          LOGGER.log(Level.INFO, "- " + folder.getFullName());
        }
      }
    } finally {
      if (store != null && store.isConnected()) {
        try {
          store.close();
        } catch (MessagingException e) {
          LOGGER.log(Level.INFO, "Kon store niet sluiten: " + e.getMessage());
        }
      }
    }
  }

  private static void printFolders(Folder[] folders, int level)
      throws MessagingException {
    String indent = "  ".repeat(level);
    for (Folder folder : folders) {
      LOGGER.log(Level.INFO, indent + "- " + folder.getFullName() + " ("
          + folder.getType() + ") Berichten: " + folder.getMessageCount());
      if ((folder.getType() & Folder.HOLDS_FOLDERS) != 0) {
        printFolders(folder.list(), level + 1);
      }
    }
  }

  public static void main(String[] args) throws MessagingException {
    if (args.length < 4) {
      LOGGER.log(Level.INFO,
          "Gebruik: GmailFolderLister <host> <user> <password> <port>");
      System.exit(1);
    }
    listFolders(args[0], args[1], args[2], Integer.parseInt(args[3]));
  }
}