package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AccountTest {

  @Test
  void defaults_zijnCorrect() {
    Account a = new Account();
    assertNull(a.getEmail());
    assertNull(a.getPassword());
    assertNull(a.getImapHost());
    assertTrue(a.isSsl());
    assertEquals("", a.getDestination());
    assertEquals("", a.getProvider());
  }

  @Test
  void settersEnGetters_werken() {
    Account a = new Account();
    a.setEmail("user@example.com");
    a.setPassword("secret");
    a.setImapHost("imap.example.com");
    a.setSsl(false);
    a.setDestination("dest");
    a.setProvider("Gmail");

    assertEquals("user@example.com", a.getEmail());
    assertEquals("secret", a.getPassword());
    assertEquals("imap.example.com", a.getImapHost());
    assertFalse(a.isSsl());
    assertEquals("dest", a.getDestination());
    assertEquals("Gmail", a.getProvider());
  }
}