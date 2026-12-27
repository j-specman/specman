package specman.link.classman;

import java.io.File;
import java.lang.ref.SoftReference;

/** The text of a model file, which memory may take back, and the state of the file when it was read. */
final class CachedModelFileText {
  private final long lastModified;
  private final long length;
  private final SoftReference<String> text;

  CachedModelFileText(File file, String text) {
    this.lastModified = file.lastModified();
    this.length = file.length();
    this.text = new SoftReference<>(text);
  }

  /** @return the text, null if the file changed since it was read or memory took the text back */
  String textOf(File file) {
    return file.lastModified() == lastModified && file.length() == length ? text.get() : null;
  }
}
