package common.file;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

/** Watches files for modification, any number of them, each for any number of listeners. A {@link WatchService} can only
 * watch directories, so the parent directory of a file is registered, once for all files in it, and the events are
 * filtered by file name. The listeners run on the watcher thread, so they must hand over to the EDT themselves. A
 * listener may be called several times for a single change (e.g. truncate + write) and even without a change of the
 * file (e.g. on {@link java.nio.file.StandardWatchEventKinds#OVERFLOW}).
 * <p>
 * For technical reasons, file creation must be watched too, not just modification: on Windows,
 * an atomic replace of an already-existing file (write to a temp file, then rename over the target —
 * the safe way many tools, including editors that write the working copy externally, avoid leaving
 * a corrupt partial write) is reported as {@code ENTRY_CREATE}, not {@code ENTRY_MODIFY}. See
 * {@code WorkingCopyWatcherTest.atomicReplaceIsReported}. */
public class FileChangeWatcher implements Closeable {
  private final List<FileWatch> watches = new ArrayList<>();
  private final Map<Path, WatchKey> keysByDirectory = new HashMap<>();
  private WatchService watchService;

  /** Calls the listener when the file changes. The file need not exist yet, its directory has to. */
  public synchronized FileWatch watch(File file, Runnable listener) throws IOException {
    createWatchServiceThread();
    Path path = file.toPath().toAbsolutePath();
    Path directory = path.getParent();
    if (!keysByDirectory.containsKey(directory)) {
      keysByDirectory.put(directory, directory.register(watchService, ENTRY_CREATE, ENTRY_MODIFY));
    }
    FileWatch watch = new FileWatch(this, path, listener);
    watches.add(watch);
    return watch;
  }

  synchronized void unwatch(FileWatch watch) {
    watches.remove(watch);
    Path directory = watch.file().getParent();
    boolean directoryStillWatched = watches.stream().anyMatch(other -> other.file().getParent().equals(directory));
    if (!directoryStillWatched) {
      WatchKey key = keysByDirectory.remove(directory);
      if (key != null) {
        key.cancel();
      }
    }
  }

  private void createWatchServiceThread() throws IOException {
    if (watchService == null) {
      watchService = FileSystems.getDefault().newWatchService();
      WatchService service = watchService;
      Thread thread = new Thread(() -> processEvents(service), "file-change-watcher");
      thread.setDaemon(true);
      thread.start();
    }
  }

  private void processEvents(WatchService service) {
    while (true) {
      WatchKey key;
      try {
        key = service.take();
      }
      catch (InterruptedException | ClosedWatchServiceException e) {
        return;
      }
      // Always drain the events, otherwise reset() signals the key again immediately
      List<WatchEvent<?>> events = key.pollEvents();
      try {
        listenersConcerned((Path) key.watchable(), events).forEach(Runnable::run);
      }
      catch (RuntimeException e) {
        e.printStackTrace();
      }
      key.reset();
    }
  }

  private synchronized List<Runnable> listenersConcerned(Path directory, List<WatchEvent<?>> events) {
    boolean overflow = events.stream().anyMatch(event -> event.kind() == OVERFLOW);
    return watches.stream()
      .filter(watch -> watch.file().getParent().equals(directory))
      .filter(watch -> overflow || events.stream().anyMatch(event -> watch.file().getFileName().equals(event.context())))
      .map(FileWatch::listener)
      .toList();
  }

  @Override
  public synchronized void close() throws IOException {
    if (watchService != null) {
      watchService.close();
    }
  }
}
