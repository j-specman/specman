package common.about;

/** The version of a model format, read from the name of its root class, which ends with the version as in {@code DiagramModel_V002}. */
public final class ModelVersion {
  private ModelVersion() {}

  /** @return the version at the end of the class name, like V002 */
  public static String of(Class<?> rootClass) {
    return suffixOf(rootClass.getSimpleName());
  }

  static String suffixOf(String className) {
    int separator = className.lastIndexOf('_');
    if (separator < 0 || separator == className.length() - 1) {
      throw new IllegalArgumentException(className + " has no version suffix like _V001");
    }
    return className.substring(separator + 1);
  }
}
