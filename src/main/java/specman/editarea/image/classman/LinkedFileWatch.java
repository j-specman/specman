package specman.editarea.image.classman;

import common.file.FileChangeWatcher;
import common.file.FileWatch;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Tells a diagram that the file its link leads to has changed, on the EDT. A single change often shows as several
 * events, e.g. when the file is truncated and written, so the diagram is told once the events have died down. */
final class LinkedFileWatch {
  private static final Logger LOGGER = Logger.getLogger(LinkedFileWatch.class.getName());
  private static final FileChangeWatcher WATCHER = new FileChangeWatcher();
  private static final int DEBOUNCE_MS = 500;

  private final Timer debounce;
  private File file;
  private FileWatch watch;

  /** @param onChange runs on the EDT */
  LinkedFileWatch(Runnable onChange) {
    debounce = new Timer(DEBOUNCE_MS, event -> onChange.run());
    debounce.setRepeats(false);
  }

  /** Watches the file instead of the one before. Null stops watching. A file in a directory which doesn't exist can't
   * be watched, the diagram then shows what the link leads to when it is shown the next time. */
  void watch(File newFile) {
    if (newFile == null ? file == null : newFile.equals(file)) {
      return;
    }
    stop();
    if (newFile == null) {
      return;
    }
    try {
      watch = WATCHER.watch(newFile, () -> SwingUtilities.invokeLater(debounce::restart));
      file = newFile;
    }
    catch (IOException cantWatch) {
      LOGGER.log(Level.FINE, "Linked file can't be watched: " + newFile, cantWatch);
    }
  }

  void stop() {
    if (watch != null) {
      watch.close();
      watch = null;
    }
    file = null;
    debounce.stop();
  }
}
