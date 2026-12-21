package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

class CancelledExceptionTest {

  @Test
  void defaultConstructor_heeftStandaardMessage() {
    CancelledException ex = new CancelledException();
    assertEquals("Generatie geannuleerd", ex.getMessage());
  }

  @Test
  void messageConstructor_gebruiktOpgegevenMessage() {
    CancelledException ex = new CancelledException("eigen melding");
    assertEquals("eigen melding", ex.getMessage());
  }

  @Test
  void isEenException() {
    assertInstanceOf(Exception.class, new CancelledException());
  }
}