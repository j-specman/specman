package common.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Writes a text file so that a reader, or a watcher, never sees it half written, and an error leaves the old file as it was. */
public final class AtomicTextFile {
  private static final String TEMPORARY_EXTENSION = ".tmp";

  private AtomicTextFile() {
  }

  /** Writes the text, in UTF-8, to a temporary file beside the target and then replaces the target with it. */
  public static void write(Path target, String text) throws IOException {
    Path temporary = target.resolveSibling(target.getFileName() + TEMPORARY_EXTENSION);
    Files.writeString(temporary, text);
    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
  }
}
