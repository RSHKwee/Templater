package kwee.templater.library;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.File;

import org.junit.jupiter.api.Test;

class GenerationListenerTest {

  @Test
  void NONE_doetNietsEnAnnuleertNooit() {
    GenerationListener l = GenerationListener.NONE;
    l.status("x");
    l.progress(1, 2);
    l.log("y");
    l.outputFile(new File("z"));
    assertFalse(l.isCancelled());
  }
}