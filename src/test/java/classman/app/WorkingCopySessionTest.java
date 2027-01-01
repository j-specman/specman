package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.LiveModelSaver;
import common.file.AtomicTextFile;
import common.file.WorkingCopyFiles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The working copy follows the model in the window, and the model in the window follows the working copy. */
class WorkingCopySessionTest {
  private static final int WAIT_SECONDS = 10;
  private static final int POLL_MILLIS = 50;
  private static final int SHORT_INTERVAL_MS = 100;

  @TempDir
  Path directory;

  private final AtomicReference<ClassmanModel_LIMO> shown = new AtomicReference<>();
  private Path file;
  private Path workingCopy;
  private WorkingCopySession session;

  @BeforeEach
  void setUp() throws Exception {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(2));
    model.createPackage(model.root(), "Core");
    shown.set(model);
    file = directory.resolve("bank.clm");
    Files.writeString(file, LiveModelSaver.saveText(model));
    workingCopy = WorkingCopyFiles.workingCopyFor(file.toFile()).toPath();
    session = new WorkingCopySession(null, shown::get, shown::set, SHORT_INTERVAL_MS, SHORT_INTERVAL_MS);
    session.start(file, model, false);
  }

  /** Starting makes the working copy a copy of the file. */
  @Test
  void workingCopyStartsAsCopy() throws Exception {
    assertEquals(Files.readString(file), Files.readString(workingCopy));
  }

  /** A change of the model arrives in the working copy, and the file stays as it is. */
  @Test
  void changesGoToWorkingCopy() throws Exception {
    String savedFile = Files.readString(file);

    ClassmanModel_LIMO model = shown.get();
    model.createPackage(model.root(), "Billing");

    waitUntil(() -> readQuietly(workingCopy).contains("package Billing"));
    assertEquals(savedFile, Files.readString(file));
  }

  /** After stop the session leaves the files alone: a model which has no file now isn't written to the working copy of the
   * one before, and what happens to that working copy doesn't replace the model. */
  @Test
  void stoppedSessionLeavesFilesAlone() throws Exception {
    session.stop();
    ClassmanModel_LIMO model = shown.get();

    model.createPackage(model.root(), "Billing");
    AtomicTextFile.write(workingCopy, "outside\n");
    Thread.sleep(4L * SHORT_INTERVAL_MS);

    assertEquals("outside\n", Files.readString(workingCopy));
    assertEquals(model, shown.get());
  }

  /** The working copy doesn't outlive the work on the file: closing the program leaves nothing beside the file. */
  @Test
  void stoppingDeletesWorkingCopy() {
    session.stop();

    assertFalse(Files.exists(workingCopy));
  }

  /** The model file is never touched when the session ends, whatever the model in the window says. */
  @Test
  void stoppingKeepsModelFile() throws Exception {
    String saved = Files.readString(file);
    shown.get().createPackage(shown.get().root(), "Billing");

    session.stop();

    assertEquals(saved, Files.readString(file));
  }

  /** Opening the open file again after giving up its changes: the working copy with those changes is gone. */
  @Test
  void reopeningDiscardsWorkingCopy() throws Exception {
    AtomicTextFile.write(workingCopy, "changes which the user gave up\n");

    session.discardForReopening(file);

    assertFalse(Files.exists(workingCopy));
  }

  /** Trying to open another file doesn't touch the working copy of the open one: that file stays open if the other one
   * can't be loaded. The working copy goes when the other file is shown, see {@link #otherFileTakesOverWorkingCopy}. */
  @Test
  void openingAttemptLeavesOpenFileAlone() throws Exception {
    session.discardForReopening(directory.resolve("other.clm"));

    assertTrue(Files.exists(workingCopy));
  }

  /** Working with another file ends the work on the first, whose working copy goes. */
  @Test
  void otherFileTakesOverWorkingCopy() throws Exception {
    Path other = directory.resolve("other.clm");
    Files.writeString(other, Files.readString(file));

    session.start(other, shown.get(), false);

    assertFalse(Files.exists(workingCopy));
    assertTrue(Files.exists(WorkingCopyFiles.workingCopyFor(other.toFile()).toPath()));
  }

  /** What is written to the working copy from outside replaces the model, which then has no undo steps. */
  @Test
  void outsideChangeReplacesModel() throws Exception {
    ClassmanModel_LIMO old = shown.get();
    old.createPackage(old.root(), "Mine");
    ClassmanModel_LIMO agentsModel = LiveModelLoader.loadText(LiveModelSaver.saveText(old));
    agentsModel.createPackage(agentsModel.root(), "Agents");

    AtomicTextFile.write(workingCopy, LiveModelSaver.saveText(agentsModel));

    waitUntil(() -> shown.get() != old);
    assertEquals(List.of("Core", "Mine", "Agents"), shown.get().root().children().stream().map(node -> node.name.get()).toList());
    assertFalse(shown.get().canUndo());
  }

  private static String readQuietly(Path path) {
    try {
      return Files.readString(path);
    }
    catch (Exception e) {
      return "";
    }
  }

  private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
    long end = System.currentTimeMillis() + WAIT_SECONDS * 1000L;
    while (!condition.getAsBoolean()) {
      if (System.currentTimeMillis() > end) {
        throw new AssertionError("Nothing happened within " + WAIT_SECONDS + " seconds.");
      }
      Thread.sleep(POLL_MILLIS);
    }
  }
}
