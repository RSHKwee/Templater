package kwee.templater.main;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MainTest {

  private PrintStream origineelOut;
  private ByteArrayOutputStream capture;

  @BeforeEach
  void setup() {
    origineelOut = System.out;
    capture = new ByteArrayOutputStream();
    System.setOut(new PrintStream(capture));
  }

  @AfterEach
  void cleanup() {
    System.setOut(origineelOut);
  }

  @Test
  void help_geeftGeenExit() {
    assertDoesNotThrow(() -> Main.main(new String[] { "--help" }));
  }

  @Test
  void help_short_geeftGeenExit() {
    assertDoesNotThrow(() -> Main.main(new String[] { "-h" }));
  }

  @Test
  void help_question_geeftGeenExit() {
    assertDoesNotThrow(() -> Main.main(new String[] { "-?" }));
  }

  @Test
  void help_printUsageBevatGebruik() {
    Main.main(new String[] { "--help" });
    String output = capture.toString();
    org.junit.jupiter.api.Assertions.assertTrue(output.contains("Gebruik:"));
    org.junit.jupiter.api.Assertions.assertTrue(output.contains("--template"));
  }
}