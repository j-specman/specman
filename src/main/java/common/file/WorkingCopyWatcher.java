package common.file;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;

/** Watches a single file for modification, and a new one instead of the one before when asked to. See
 * {@link FileChangeWatcher} for what the callback gets and has to do. */
public class WorkingCopyWatcher implements Closeable {
  private final FileChangeWatcher watcher = new FileChangeWatcher();
  private final Runnable onWorkingCopyChanged;
  private FileWatch current;

  public WorkingCopyWatcher(Runnable onWorkingCopyChanged) {
    this.onWorkingCopyChanged = onWorkingCopyChanged;
  }

  /** Watches the passed file instead of the previously watched one. The file need not exist yet. */
  public synchronized void watch(File file) throws IOException {
    FileWatch previous = current;
    current = watcher.watch(file, onWorkingCopyChanged);
    if (previous != null) {
      previous.close();
    }
  }

  @Override
  public void close() throws IOException {
    watcher.close();
  }
}
