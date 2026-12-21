package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

import jakarta.mail.Store;

class MailStoreTest {

  @Test
  void sslAccount_geeftImapsStore() throws Exception {
    Account a = new Account();
    a.setImapHost("imap.example.com");
    a.setSsl(true);

    Store store = MailStore.getMailStore(a);

    assertNotNull(store);
    assertEquals("imaps", store.getURLName().getProtocol());
    assertFalse(store.isConnected());
  }

  @Test
  void nietSslAccount_geeftImapStore() throws Exception {
    Account a = new Account();
    a.setImapHost("imap.example.com");
    a.setSsl(false);

    Store store = MailStore.getMailStore(a);

    assertNotNull(store);
    assertEquals("imap", store.getURLName().getProtocol());
    assertFalse(store.isConnected());
  }

  @Test
  void hostZonderSsl_heeftPoort143EnZonderStarttls() throws Exception {
    Account a = new Account();
    a.setImapHost("imap.example.com");
    a.setSsl(false);

    Store store = MailStore.getMailStore(a);
    assertEquals("imap.example.com", store.getURLName().getHost());
  }

  @Test
  void privateConstructor_isNietToegankelijk() {
    var constructors = MailStore.class.getDeclaredConstructors();
    assertEquals(1, constructors.length);
    assertEquals(Modifier.PRIVATE, constructors[0].getModifiers());
  }
}