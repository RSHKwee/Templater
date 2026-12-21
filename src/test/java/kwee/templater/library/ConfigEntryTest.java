package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConfigEntryTest {

  @Test
  void defaultConstructor_geeftLegeProperties() {
    ConfigEntry e = new ConfigEntry();
    assertEquals("", e.getTemplate());
    assertEquals("", e.getOutput());
    assertTrue(e.isEenBestand());
    assertFalse(e.isLoopInJava());
  }

  @Test
  void parameterConstructor_zetWaarden() {
    ConfigEntry e = new ConfigEntry("tpl.vm", "out.txt", false, true);
    assertEquals("tpl.vm", e.getTemplate());
    assertEquals("out.txt", e.getOutput());
    assertFalse(e.isEenBestand());
    assertTrue(e.isLoopInJava());
  }

  @Test
  void nullWaarden_wordenLeeg() {
    ConfigEntry e = new ConfigEntry(null, null, true, false);
    assertEquals("", e.getTemplate());
    assertEquals("", e.getOutput());
  }

  @Test
  void getName_geeftBestandsnaam() {
    ConfigEntry e = new ConfigEntry("/pad/naar/tpl.vm", "out.txt", true, false);
    assertEquals("tpl.vm", e.getName());
  }

  @Test
  void getName_legeTemplate_geeftLeeg() {
    ConfigEntry e = new ConfigEntry();
    assertEquals("", e.getName());
  }

  @Test
  void defaultOutputVoor_vervangtExtensie() {
    assertEquals("tpl.txt", ConfigEntry.defaultOutputVoor("/a/b/tpl.vm"));
    assertEquals("tpl.txt", ConfigEntry.defaultOutputVoor("tpl"));
    assertEquals(".hidden.txt", ConfigEntry.defaultOutputVoor(".hidden"));
    assertEquals("", ConfigEntry.defaultOutputVoor(""));
    assertEquals("", ConfigEntry.defaultOutputVoor(null));
  }

  @Test
  void toString_geeftNaam() {
    ConfigEntry e = new ConfigEntry("tpl.vm", "out.txt", true, false);
    assertEquals("tpl.vm", e.toString());
  }
}