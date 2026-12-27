package specman.link.classman;

import specman.util.TextFiles;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The text of model files, kept as long as memory allows and the file stays as it is, so that several links into one
 * big file read it once. A file is the same if its size and time of change are. */
final class ModelFileTexts {
  private static final Map<String, CachedModelFileText> CACHE = new ConcurrentHashMap<>();

  private ModelFileTexts() {}

  static String of(File file) throws IOException {
    String key = file.getAbsolutePath();
    CachedModelFileText cached = CACHE.get(key);
    String text = cached != null ? cached.textOf(file) : null;
    if (text == null) {
      text = TextFiles.read(file);
      CACHE.put(key, new CachedModelFileText(file, text));
    }
    return text;
  }
}
