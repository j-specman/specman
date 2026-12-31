package common.about;

import java.util.Properties;

/** The version of a product, read once from a properties file in the class path with the key {@code version}. A product
 * has a subclass which names the file and offers the version statically. */
public abstract class AbstractProductVersion {
  public static final String UNKNOWN_VERSION = "unknown";

  private final String resource;
  private Properties versionProperties;

  /** @param resource the properties file in the class path, like /specman-version.properties */
  protected AbstractProductVersion(String resource) {
    this.resource = resource;
  }

  protected synchronized String version() {
    if (versionProperties == null) {
      versionProperties = new Properties();
      try {
        versionProperties.load(AbstractProductVersion.class.getResourceAsStream(resource));
      }
      catch (Exception e) {
        e.printStackTrace();
        return UNKNOWN_VERSION;
      }
    }
    return versionProperties.getProperty("version", UNKNOWN_VERSION);
  }

  /** @return the front part of the version, everything before the second dot, so 1.2 for 1.2.34. It is the part which
   * must match when a file is loaded, to avoid a warning about a possible incompatibility. */
  protected String compatibilityVersionPrefix() {
    String version = version();
    int secondDotIndex = version.indexOf('.', version.indexOf('.') + 1);
    if (secondDotIndex != -1) {
      return version.substring(0, secondDotIndex);
    }
    return version;
  }
}
