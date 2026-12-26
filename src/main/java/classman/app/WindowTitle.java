package classman.app;

/** The title of the main window: the file of the model, with a star in front of it while the model has changes which are
 * not saved, and the name of the application. */
final class WindowTitle {
  private WindowTitle() {
  }

  /** @param fileName the name of the model file, null for a model which has none yet */
  static String of(String fileName, boolean hasUnsavedChanges) {
    String name = fileName == null ? AppTexts.UNTITLED : fileName;
    return (hasUnsavedChanges ? "*" : "") + name + " - " + AppTexts.PRODUCT;
  }
}
