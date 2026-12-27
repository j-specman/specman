package common.file;

import java.io.Closeable;
import java.nio.file.Path;

/** One file watched for a listener, see {@link FileChangeWatcher#watch}. Closing it ends the watch. */
public class FileWatch implements Closeable {
  private final FileChangeWatcher watcher;
  private final Path file;
  private final Runnable listener;

  FileWatch(FileChangeWatcher watcher, Path file, Runnable listener) {
    this.watcher = watcher;
    this.file = file;
    this.listener = listener;
  }

  Path file() { return file; }

  Runnable listener() { return listener; }

  @Override
  public void close() {
    watcher.unwatch(this);
  }
}
