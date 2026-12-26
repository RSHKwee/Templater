package kwee.templater.it;

import kwee.testutils.it.AbstractIT;

public class TemplaterIT extends AbstractIT {
  private String c_MainClass = "kwee.templater.main.Main";
  private String c_MainClassPath = "kwee/templater/main/Main.class";

  @Override
  protected String mainClassName() {
    return c_MainClass;
  }

  @Override
  protected String mainClassPath() {
    return c_MainClassPath;
  }
}