package classman;

import common.about.AbstractProductVersion;

/** The version of the Classman program, kept by hand in classman-version.properties. It is independent of the version of
 * Specman and of the version of the model format, which is the suffix of the names of the model classes. */
public class ClassmanVersion extends AbstractProductVersion {
  private static final ClassmanVersion INSTANCE = new ClassmanVersion();

  private ClassmanVersion() {
    super("/classman-version.properties");
  }

  public static String getVersion() {
    return INSTANCE.version();
  }

  public static String getCompatibilityVersionPrefix() {
    return INSTANCE.compatibilityVersionPrefix();
  }
}
