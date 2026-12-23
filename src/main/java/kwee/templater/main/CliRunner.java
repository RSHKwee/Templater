package kwee.templater.main;

import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;

import kwee.templater.library.CancelledException;
import kwee.templater.library.ExcelLezer;
import kwee.templater.library.GenerationListener;
import kwee.templater.library.GenerationService;
import kwee.logger.MyLogger;

/**
 * CLI-entrypoint: parse argumenten en roep {@link GenerationService} aan.
 */
public final class CliRunner {
  private static final Logger LOGGER = MyLogger.getLogger();

  private CliRunner() {
  }

  public static int run(CliOptions opts) {
    GenerationListener listener = new GenerationListener() {
      @Override
      public void status(String message) {
        LOGGER.log(Level.INFO, message);
      }

      @Override
      public void progress(long done, long total) {
        // CLI: no progress bar
      }

      @Override
      public boolean isCancelled() {
        return false;
      }

      @Override
      public void log(String message) {
        LOGGER.log(Level.INFO, message);
      }

      @Override
      public void outputFile(File file) {
        LOGGER.log(Level.INFO, "✅ Klaar: " + file.getAbsolutePath());
      }
    };

    try {
      LOGGER.log(Level.INFO, "🔄 Start generatie...");
      LOGGER.log(Level.INFO, "   Template: " + opts.template.getAbsolutePath());
      LOGGER.log(Level.INFO, "   Excel   : " + opts.excel.getAbsolutePath());
      LOGGER.log(Level.INFO, "   Output  : " + opts.output.getAbsolutePath());

      ExcelLezer excelLezer = new ExcelLezer(opts.excel);
      String result = GenerationService.generate(opts.template, excelLezer,
          opts.output, listener);

      LOGGER.log(Level.INFO, "✅ Opgeslagen: " + opts.output.getAbsolutePath());
      LOGGER.log(Level.INFO, "📏 Grootte: " + result.length() + " tekens");
      return 0;
    } catch (CancelledException ex) {
      LOGGER.log(Level.INFO, "⏹️ " + ex.getMessage());
      return 4;
    } catch (Exception ex) {
      LOGGER.log(Level.INFO, "❌ Fout: " + ex.getMessage());
      ex.printStackTrace(System.err);
      return 1;
    }
  }
}