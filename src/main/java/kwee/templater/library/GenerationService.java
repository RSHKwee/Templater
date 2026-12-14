package kwee.templater.library;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.runtime.RuntimeConstants;

import kwee.templater.main.UserSetting;
import kwee.library.FileUtils;
import kwee.logger.MyLogger;

/**
 * @formatter:off
 * Combined genaration logic for CLI and GUI.
 * 
 * Aanroep  Uitkomst
 * generateOneOrPerRow(t, e, o, null, listener)  
 *                                    generate(...) — template-loop, één bestand
 * generateOneOrPerRow(t, e, o, opts, listener) 
 *     met opts.allInOneFile=false    generatePerRow(...) — N bestanden
 * generateOneOrPerRow(t, e, o, opts, ROWS_LIST, listener)
 *     met opts.allInOneFile=true     generate(...) — template-loop, één bestand
 * generateOneOrPerRow(t, e, o, opts, PER_ROW_MERGE, listener) 
 *     met opts.allInOneFile=true     generateCombinedPerRow(...) — Java-loop, één bestand
 * generateCombinedPerRow(t, e, o, opts, listener) 
 *     direct Java-loop, één bestand
 * generate(t, e, o, listener) direct  template-loop, één bestand
 * 
 * @formatter:on
 */
public final class GenerationService {
  private static final Logger LOGGER = MyLogger.getLogger();
  public static UserSetting m_param = new UserSetting();

  /**
   * Private constructor
   */
  private GenerationService() {
  }

  // ------------------------------------------------------------------
  // Geneste types
  // ------------------------------------------------------------------
  /**
   * Class PerRowOptions
   */
  public static final class PerRowOptions {
    public String subdirColumn = "Subdir";
    public String prefixColumn = "Prefix";
    public String extColumn = "Ext";
    public String defaultExt = "txt";
    public File outputRoot;
    public String rowVarName = "row";
    public boolean exposeRowNumber = true;
    public boolean sanitizeFilenames = true;
    public boolean allowEmptyExtension = true;
    public boolean allInOneFile = false;
    public boolean exposeColumnsAsVariables = false;
    public boolean legacyVariableNames = false;

    public PerRowOptions(File outputRoot) {
      this.outputRoot = outputRoot;
    }
  }

  public enum CombinedMode {
    ROWS_LIST, PER_ROW_MERGE
  }

  // ------------------------------------------------------------------
  // Excel-cache
  // ------------------------------------------------------------------

  /** Vingerafdruk van een Excel-bestand: pad + mtime + size. */
  private record ExcelFingerprint(String path, long lastModified, long size) {
    static ExcelFingerprint of(File f) {
      return new ExcelFingerprint(f.getAbsolutePath(), f.lastModified(),
          f.length());
    }
  }

  // ------------------------------------------------------------------
  // Publieke API
  // ------------------------------------------------------------------
  /**
   * @formatter:off
   * Template defines loop-variant:
   *     {@code #foreach($row in $rows)};
   *
   * Results in one combined file.
   * 
   * @param templateFile
   * @param excelFile
   * @param outputFile
   * @param listener
   * @return
   * @throws IOException
   * @throws CancelledException
   * 
   * @formatter:on
   */
  public static String generate(File templateFile, File excelFile,
      File outputFile, GenerationListener listener)
      throws IOException, CancelledException {
    return renderToFile(templateFile, excelFile, outputFile, null, false,
        listener);
  }

  /**
   * Dispatch-methode. {@code opts == null} → template-loop ({@link #generate}).
   * Anders: {@code allInOneFile} bepaalt of de Java-loop één bestand
   * ({@link #generateCombinedPerRow}) of N bestanden ({@link #generatePerRow})
   * oplevert.
   */
  public static String generateOneOrPerRow(File templateFile, File excelFile,
      File outputFile, PerRowOptions opts, GenerationListener listener)
      throws IOException, CancelledException {
    return generateOneOrPerRow(templateFile, excelFile, outputFile, opts,
        CombinedMode.ROWS_LIST, listener);
  }

  public static String generateOneOrPerRow(File templateFile, File excelFile,
      File outputFile, PerRowOptions opts, CombinedMode mode,
      GenerationListener listener) throws IOException, CancelledException {

    // Geen per-rij-opties → template doet de loop.
    if (opts == null) {
      return generate(templateFile, excelFile, outputFile, listener);
    }

    if (opts.allInOneFile) {
      return (mode == CombinedMode.PER_ROW_MERGE)
          ? generateCombinedPerRow(templateFile, excelFile, outputFile, opts,
              listener)
          : generate(templateFile, excelFile, outputFile, listener);
    }
    return generatePerRow(templateFile, excelFile, opts, listener).toString();
  }

  public static List<File> generatePerRow(File templateFile, File excelFile,
      PerRowOptions opts, GenerationListener listener)
      throws IOException, CancelledException {

    listener = orNone(listener);
    if (opts == null || opts.outputRoot == null) {
      throw new IllegalArgumentException(
          "PerRowOptions.outputRoot is verplicht");
    }

    listener.status("🔄 Start per-rij generatie...");
    listener.progress(0, 1);
    checkCancelled(listener);

    List<Map<String, String>> rows = loadRows(excelFile, listener);
    Template template = loadTemplate(templateFile);

    String dirPrefix = resolveDirPrefix(templateFile);
    ensureDirectory(opts.outputRoot);

    List<File> written = new ArrayList<>();
    long total = Math.max(1, rows.size());
    long done = 0;

    for (Map<String, String> row : rows) {
      checkCancelled(listener);
      int rownr = (int) done + 1;

      File outputFile = buildOutputFile(row, rownr, opts, dirPrefix);
      ensureDirectory(outputFile.getParentFile());

      VelocityContext context = buildRowContext(row, rows, rownr, opts);
      listener
          .status("⚙️ Rij " + rownr + " / " + rows.size() + " samenvoegen...");
      String finalOutput = mergeToString(template, context);
      checkCancelled(listener);

      try (FileOutputStream fos = new FileOutputStream(outputFile)) {
        fos.write(finalOutput.getBytes(StandardCharsets.UTF_8));
      }
      written.add(outputFile);
      LOGGER.log(Level.INFO,
          " 💾 Schrijven naar " + outputFile.getAbsolutePath());
      listener.outputFile(outputFile); // <-- nieuw, per rij

      done++;
      listener.progress(done, total);
    }

    listener.status("✅ Klaar: " + written.size() + " bestand(en) geschreven.");
    listener.progress(1, 1);
    return written;
  }

  public static String generateCombinedPerRow(File templateFile, File excelFile,
      File outputFile, PerRowOptions opts, GenerationListener listener)
      throws IOException, CancelledException {
    return renderToFile(templateFile, excelFile, outputFile,
        opts == null ? new PerRowOptions(null) : opts, true, listener);
  }

  // ------------------------------------------------------------------
  // Gedeelde rendermachine voor generate + generateCombinedPerRow
  // ------------------------------------------------------------------

  /**
   * Rendert een template naar {@code outputFile}.
   *
   * @param perRow {@code true} → template wordt per rij gemerged (één blok per
   *               rij); {@code false} → template wordt één keer gemerged met de
   *               volledige rows-lijst in de context (template doet zelf
   *               {@code #foreach}).
   */
  private static String renderToFile(File templateFile, File excelFile,
      File outputFile, PerRowOptions opts, boolean perRow,
      GenerationListener listener) throws IOException, CancelledException {

    listener = orNone(listener);
    listener.status(perRow ? "🔄 Start gecombineerde generatie..."
        : "🔄 Start generatie...");
    listener.progress(0, 1);
    checkCancelled(listener);

    List<Map<String, String>> rows = loadRows(excelFile, listener);
    Template template = loadTemplate(templateFile);
    checkCancelled(listener);

    // Bepaal het definitieve doelbestand:
    // - perRow=true → output-root + template-subdir + bestandsnaam
    // - perRow=false → outputFile ongewijzigd (template doet zelf #foreach)
    // File targetFile = perRow ? new File(
    // new File(outputFile.getParentFile(), resolveDirPrefix(templateFile)),
    // outputFile.getName()) : outputFile;
    File targetFile = new File(
        new File(outputFile.getParentFile(), resolveDirPrefix(templateFile)),
        outputFile.getName());
    ensureDirectory(targetFile.getParentFile());

    listener.status("⚙️ Template samenvoegen...");

    String result = perRow
        ? renderPerRow(template, rows, opts, targetFile, listener)
        : renderSingle(template, rows, targetFile, listener);

    if (perRow) {
      listener.status("✅ Klaar: " + rows.size() + " blok(ken) in één bestand: "
          + outputFile.getAbsolutePath());
      LOGGER.log(Level.INFO, "✅ Klaar: " + rows.size()
          + " blok(ken) in één bestand: " + outputFile.getAbsolutePath());
    } else {
      listener.status("✅ Klaar.");
      LOGGER.log(Level.INFO, "✅ Klaar.");
    }
    listener.progress(1, 1);
    return result;
  }

  /** Eén merge over de volledige rows-lijst; resultaat in geheugen. */
  private static String renderSingle(Template template,
      List<Map<String, String>> rows, File outputFile,
      GenerationListener listener) throws IOException, CancelledException {

    VelocityContext context = buildBaseContext(rows);
    String output = mergeToString(template, context);
    checkCancelled(listener);

    listener.status("💾 Opslaan...");
    try (FileOutputStream fos = new FileOutputStream(outputFile)) {
      fos.write(output.getBytes(StandardCharsets.UTF_8));
    }
    LOGGER.log(Level.INFO, "💾 Schrijven naar " + outputFile.getAbsolutePath());
    listener.outputFile(outputFile); // <-- nieuw
    return output;
  }

  /** Streaming merge: één blok per rij naar dezelfde writer. */
  private static String renderPerRow(Template template,
      List<Map<String, String>> rows, PerRowOptions opts, File outputFile,
      GenerationListener listener) throws IOException, CancelledException {

    long total = Math.max(1, rows.size());
    long done = 0;

    try (
        Writer writer = new OutputStreamWriter(new FileOutputStream(outputFile),
            StandardCharsets.UTF_8)) {

      for (Map<String, String> row : rows) {
        checkCancelled(listener);
        int rownr = (int) done + 1;
        VelocityContext context = buildRowContext(row, rows, rownr, opts);
        listener.status(
            "⚙️ Rij " + rownr + " / " + rows.size() + " samenvoegen...");
        template.merge(context, writer);
        done++;
        listener.progress(done, total);
      }
    }
    LOGGER.log(Level.INFO, "💾 Schrijven naar " + outputFile.getAbsolutePath());
    listener.outputFile(outputFile); // <-- nieuw
    return outputFile.getAbsolutePath();
  }

  // ------------------------------------------------------------------
  // Per-row bestandsnaam-bepaling
  // ------------------------------------------------------------------

  private static File buildOutputFile(Map<String, String> row, int rownr,
      PerRowOptions opts, String dirPrefix) throws IOException {

    String subdir = value(row, opts.subdirColumn);
    String prefix = value(row, opts.prefixColumn);
    String ext = resolveExtension(row, opts);

    String baseName = opts.exposeRowNumber
        ? (prefix.isBlank() ? "row" : prefix) + "_" + rownr
        : (prefix.isBlank() ? "row" : prefix);

    if (opts.sanitizeFilenames) {
      baseName = sanitizeFilename(baseName);
      if (!opts.allowEmptyExtension) {
        ext = sanitizeFilename(ext);
      }
    }

    File targetDir = resolveTargetDir(opts, dirPrefix, subdir);
    File outputFile = new File(targetDir, baseName + "." + ext);
    int i = 0;
    while (outputFile.exists()) {
      baseName = baseName + "_" + i;
      outputFile = new File(targetDir, baseName + "." + ext);
      i++;
    }
    return outputFile;
  }

  private static String resolveExtension(Map<String, String> row,
      PerRowOptions opts) {
    String ext = value(row, opts.extColumn);
    if (ext.isEmpty()) {
      return opts.defaultExt;
    }
    return ext.replaceFirst("^\\.", "");
  }

  private static File resolveTargetDir(PerRowOptions opts, String dirPrefix,
      String subdir) {
    File targetDir = new File(opts.outputRoot, dirPrefix);
    if (subdir == null || subdir.isBlank()) {
      return targetDir;
    }
    for (String segment : subdir.replace('\\', '/').split("/")) {
      if (segment.isBlank()) {
        continue;
      }
      targetDir = new File(targetDir,
          opts.sanitizeFilenames ? sanitizeFilename(segment) : segment);
    }
    return targetDir;
  }

  // ------------------------------------------------------------------
  // Excel lezen (met cache)
  // ------------------------------------------------------------------
  @FunctionalInterface
  private interface ExcelAction<T> {
    T run() throws IOException, CancelledException;
  }

  public static synchronized List<Map<String, String>> readExcel(File excelFile,
      GenerationListener listener) throws IOException, CancelledException {

    ExcelFingerprint fp = ExcelFingerprint.of(excelFile);
    if (fp.equals(cachedFingerprint) && cachedRows != null) {
      LOGGER.log(Level.INFO, "Excel cache-hit: " + excelFile);
      listener.status("📊 " + cachedRows.size() + " rijen (cache)");
      return cachedRows;
    }

    listener.status("📊 Excel inlezen...");
    listener.progress(-1, 0);
    List<Map<String, String>> rows = readExcelWrapped(
        () -> new ExcelLezer(excelFile, listener).getExcelData());

    cachedFingerprint = fp;
    cachedRows = List.copyOf(rows);
    listener.status("📊 " + rows.size() + " rijen gelezen");
    LOGGER.log(Level.INFO, rows.size() + " rijen gelezen");
    return rows;
  }

  public static List<Map<String, String>> readExcel(File excelFile)
      throws IOException {
    try {
      return readExcel(excelFile, GenerationListener.NONE);
    } catch (CancelledException e) {
      throw new IOException(e);
    }
  }

  public static synchronized Map<String, List<Map<String, String>>> readExcelAllSheets(
      File excelFile, GenerationListener listener)
      throws IOException, CancelledException {
    listener.status("📊 Excel (alle bladen) inlezen...");
    listener.progress(-1, 0);
    Map<String, List<Map<String, String>>> data = readExcelWrapped(
        () -> new ExcelLezer(excelFile, listener).getExcelWkbData());
    listener.status("📊 " + data.size() + " blad(en) gelezen");
    return data;
  }

  private static <T> T readExcelWrapped(ExcelAction<T> action)
      throws IOException, CancelledException {
    try {
      return action.run();
    } catch (IOException e) {
      if (e.getCause() instanceof CancelledException ce) {
        throw ce;
      }
      throw e;
    }
  }

  /** Publieke utility; spiegelt ExcelLezer-conversie. */
  public static String getCellStringValue(Cell cell) {
    if (cell == null) {
      return "";
    }
    return switch (cell.getCellType()) {
    case STRING -> cell.getStringCellValue();
    case NUMERIC -> {
      if (DateUtil.isCellDateFormatted(cell)) {
        yield cell.getDateCellValue().toString();
      }
      double getal = cell.getNumericCellValue();
      if (getal == (long) getal) {
        yield String.valueOf((long) getal);
      }
      yield String.valueOf(getal);
    }
    case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
    case FORMULA -> {
      try {
        yield String.valueOf(cell.getNumericCellValue());
      } catch (Exception e) {
        yield cell.getCellFormula();
      }
    }
    default -> "";
    };
  }

  // ------------------------------------------------------------------
  // Excel-cache
  // ------------------------------------------------------------------
  private static ExcelFingerprint cachedFingerprint;
  private static List<Map<String, String>> cachedRows;

  public static synchronized void invalidateExcelCache() {
    cachedFingerprint = null;
    cachedRows = null;
    LOGGER.log(Level.INFO, "Excel-cache geleegd");
  }

  // ------------------------------------------------------------------
  // Gedeelde helpers
  // ------------------------------------------------------------------

  private static GenerationListener orNone(GenerationListener listener) {
    return listener == null ? GenerationListener.NONE : listener;
  }

  /**
   * Leest de rijen via {@link #readExcel(File, GenerationListener)}; de
   * statusmeldingen zitten daar (zodat een cache-hit correct wordt gemeld).
   */
  private static List<Map<String, String>> loadRows(File excelFile,
      GenerationListener listener) throws IOException, CancelledException {
    return readExcel(excelFile, listener);
  }

  private static Template loadTemplate(File templateFile) {
    File templateBaseDir = resolveTemplateDir(templateFile);
    VelocityEngine ve = buildVelocityEngine(templateBaseDir);
    Template template = ve.getTemplate(templateFile.getName(), "UTF-8");
    LOGGER.log(Level.INFO, "Template geladen: " + templateFile.getName());
    return template;
  }

  private static String mergeToString(Template template,
      VelocityContext context) {
    StringWriter writer = new StringWriter();
    template.merge(context, writer);
    return writer.toString();
  }

  private static void ensureDirectory(File dir) throws IOException {
    if (dir != null && !dir.exists() && !dir.mkdirs()) {
      throw new IOException("Kon map niet aanmaken: " + dir);
    }
  }

  private static String resolveDirPrefix(File templateFile) {
    File tmpFolder = new File(m_param.get_TemplateFolder());
    FileUtils.SubDirResult r = FileUtils.locate(tmpFolder.toPath(),
        templateFile.toPath());
    return switch (r.location()) {
    case IN_BASE_DIR -> "";
    case IN_SUBDIR -> r.subDir();
    case OUTSIDE_BASE_DIR -> {
      LOGGER.log(Level.INFO, "Directory buiten bereik!");
      yield "";
    }
    };
  }

  private static VelocityEngine buildVelocityEngine(File templateBaseDir) {
    VelocityEngine ve = new VelocityEngine();
    ve.setProperty(RuntimeConstants.RESOURCE_LOADERS, "file");
    ve.setProperty("resource.loader.file.path",
        templateBaseDir.getAbsolutePath());
    ve.setProperty("resource.loader.file.cache", "false");
    ve.setProperty(RuntimeConstants.INPUT_ENCODING, "UTF-8");
    ve.init();
    return ve;
  }

  private static VelocityContext buildBaseContext(
      List<Map<String, String>> rows) {
    VelocityContext context = new VelocityContext();
    context.put("rows", rows);
    context.put("rowCount", rows.size());
    context.put("timestamp", new Date());
    if (!rows.isEmpty()) {
      context.put("headers", rows.get(0).keySet());
    }
    return context;
  }

  private static VelocityContext buildRowContext(Map<String, String> row,
      List<Map<String, String>> rows, int rownr, PerRowOptions opts) {
    VelocityContext context = buildBaseContext(rows);
    context.put(opts.rowVarName, row);
    if (opts.exposeRowNumber) {
      context.put("rownr", rownr);
    }
    if (opts.exposeColumnsAsVariables) {
      for (Map.Entry<String, String> e : row.entrySet()) {
        context.put(e.getKey(), e.getValue());
      }
    }
    if (opts.legacyVariableNames) {
      context.put("rijNummer", String.valueOf(rownr));
      context.put("huidigeDatum", new Date());
    }
    return context;
  }

  static File resolveTemplateDir(File templateFile) {
    File dir = templateFile.getParentFile();
    if (dir != null && dir.isDirectory()) {
      return dir;
    }
    String[] alternatieven = { "./templates", "./src/templates",
        "./src/main/resources/templates" };
    for (String alt : alternatieven) {
      File f = new File(alt);
      if (f.isDirectory()) {
        LOGGER.log(Level.INFO,
            "Template directory gevonden: " + f.getAbsolutePath());
        return f;
      }
    }
    return new File(".");
  }

  private static String value(Map<String, String> row, String column) {
    if (column == null || column.isBlank()) {
      return "";
    }
    String v = row.get(column);
    return v == null ? "" : v.trim();
  }

  public static String sanitizeFilename(String name) {
    if (name == null) {
      return "";
    }
    String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
    cleaned = cleaned.replaceAll("[. ]+$", "");
    return cleaned.isEmpty() ? "unnamed" : cleaned;
  }

  private static void checkCancelled(GenerationListener listener)
      throws CancelledException {
    if (listener.isCancelled()) {
      throw new CancelledException();
    }
  }
}