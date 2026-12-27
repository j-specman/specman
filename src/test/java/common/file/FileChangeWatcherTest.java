package common.file;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Several files in one directory, each with a listener of its own. */
class FileChangeWatcherTest {
  private static final long CHANGE_TIMEOUT_SECONDS = 10;
  private static final long SILENCE_MILLIS = 1000;

  @TempDir
  Path tempDir;

  private final FileChangeWatcher watcher = new FileChangeWatcher();
  private final Semaphore firstChanges = new Semaphore(0);
  private final Semaphore secondChanges = new Semaphore(0);

  // The watcher holds a handle on the watched directory which prevents deleting it on Windows
  @AfterEach
  void closeWatcher() throws IOException {
    watcher.close();
  }

  /** Only the listener of the file which changed is called. */
  @Test
  void eachFileHasItsOwnListener() throws Exception {
    Path first = Files.writeString(tempDir.resolve("first.clm"), "v1");
    Path second = Files.writeString(tempDir.resolve("second.clm"), "v1");
    watcher.watch(first.toFile(), firstChanges::release);
    watcher.watch(second.toFile(), secondChanges::release);

    Files.writeString(second, "v2");

    assertTrue(secondChanges.tryAcquire(CHANGE_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    assertFalse(firstChanges.tryAcquire(SILENCE_MILLIS, TimeUnit.MILLISECONDS));
  }

  /** After the watch is closed nothing is reported to its listener, the other file in the directory is still watched. */
  @Test
  void closedWatchIsSilent() throws Exception {
    Path first = Files.writeString(tempDir.resolve("first.clm"), "v1");
    Path second = Files.writeString(tempDir.resolve("second.clm"), "v1");
    FileWatch firstWatch = watcher.watch(first.toFile(), firstChanges::release);
    watcher.watch(second.toFile(), secondChanges::release);
    firstWatch.close();

    Files.writeString(first, "v2");
    Files.writeString(second, "v2");

    assertTrue(secondChanges.tryAcquire(CHANGE_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    assertFalse(firstChanges.tryAcquire(SILENCE_MILLIS, TimeUnit.MILLISECONDS));
  }
}
