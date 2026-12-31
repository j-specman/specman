package specman;

import common.about.AbstractProductVersion;

public class SpecmanVersion extends AbstractProductVersion {
  private static final SpecmanVersion INSTANCE = new SpecmanVersion();

  private SpecmanVersion() {
    super("/specman-version.properties");
  }

  public static String getVersion() {
    return INSTANCE.version();
  }

  public static String getCompatibilityVersionPrefix() {
    return INSTANCE.compatibilityVersionPrefix();
  }
}
