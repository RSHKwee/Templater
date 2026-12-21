package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AccountsTest {

  @Test
  void readAccountsFromExcel_maptKolommenCorrect() {
    List<Map<String, String>> data = List.of(
        Map.of("RETRIEVERSERVER", "imap.gmail.com", "RETRIEVERPASSWORD", "pw1",
            "RETRIEVERUSER", "a@b.com", "RETRIEVERTYPE", "SSL",
            "DESTINATIONADRESS", "dest1", "PREFIX", "Gmail"),
        Map.of("RETRIEVERSERVER", "imap.other.com", "RETRIEVERPASSWORD", "pw2",
            "RETRIEVERUSER", "c@d.com", "RETRIEVERTYPE", "PLAIN",
            "DESTINATIONADRESS", "dest2", "PREFIX", "Other"));

    Accounts accounts = new Accounts(data);
    List<Account> result = accounts.readAccountsFromExcel();

    assertEquals(2, result.size());
    Account a0 = result.get(0);
    assertEquals("imap.gmail.com", a0.getImapHost());
    assertEquals("pw1", a0.getPassword());
    assertEquals("a@b.com", a0.getEmail());
    assertTrue(a0.isSsl());
    assertEquals("dest1", a0.getDestination());
    assertEquals("Gmail", a0.getProvider());

    Account a1 = result.get(1);
    assertFalse(a1.isSsl());
    assertEquals("Other", a1.getProvider());
  }

  @Test
  void readAccountsFromExcel_legeData_geeftLegeLijst() {
    Accounts accounts = new Accounts(List.of());
    assertTrue(accounts.readAccountsFromExcel().isEmpty());
  }
}