package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.ModelLoadException;
import common.file.AtomicTextFile;
import common.file.WorkingCopyFiles;
import common.file.WorkingCopyWatcher;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The working copy of the model file which is open. The model in the window is written to it every few seconds when it
 * has changed, so that an agent can read what the user did, and when something else changes it, which is what the agent
 * does, the model in the window is replaced by what it says. The model file itself is written only when the user saves.
 * <p>
 * A model which is replaced has no undo history: the steps of the user would refer to things which the agent may have
 * changed or removed.
 */
class WorkingCopySession {
  static final int AUTOSAVE_MS = 5000;
  static final int DEBOUNCE_MS = 500;

  private final Component parent;
  private final Supplier<ClassmanModel_LIMO> currentModel;
  private final Consumer<ClassmanModel_LIMO> replaceModel;
  private final Timer autosaveTimer;
  private final Timer loadTimer;
  private final WorkingCopyWatcher watcher;
  private File modelFile;
  private long lastSeenTimestamp;
  private int lastWrittenHash;

  /**
   * @param currentModel gives the model which the window shows
   * @param replaceModel shows another model in the window instead, one which has been read from the working copy
   */
  WorkingCopySession(Component parent, Supplier<ClassmanModel_LIMO> currentModel, Consumer<ClassmanModel_LIMO> replaceModel) {
    this(parent, currentModel, replaceModel, AUTOSAVE_MS, DEBOUNCE_MS);
  }

  /** For tests, which can't wait for the intervals of the application. */
  WorkingCopySession(Component parent, Supplier<ClassmanModel_LIMO> currentModel, Consumer<ClassmanModel_LIMO> replaceModel,
                     int autosaveMs, int debounceMs) {
    this.parent = parent;
    this.currentModel = currentModel;
    this.replaceModel = replaceModel;
    this.autosaveTimer = new Timer(autosaveMs, e -> autosave());
    this.loadTimer = new Timer(debounceMs, e -> loadIfChanged());
    loadTimer.setRepeats(false);
    this.watcher = new WorkingCopyWatcher(() -> SwingUtilities.invokeLater(loadTimer::restart));
  }

  /**
   * Starts to work with the working copy of the file.
   * @param model the model which the window shows now
   * @param workingCopyUsed true if the model was read from the working copy and not from the file, which has then to stay
   */
  void start(Path file, ClassmanModel_LIMO model, boolean workingCopyUsed) {
    modelFile = file.toFile();
    lastWrittenHash = hashOf(model);
    if (!workingCopyUsed) {
      createWorkingCopy();
    }
    lastSeenTimestamp = WorkingCopyFiles.workingCopyFor(modelFile).lastModified();
    try {
      watcher.watch(WorkingCopyFiles.workingCopyFor(modelFile));
    }
    catch (IOException e) {
      tell(AppTexts.WORKING_COPY_FAILED, e.getMessage());
    }
    autosaveTimer.start();
  }

  /** Stops working with the working copy of the file, for a model which has no file now. */
  void stop() {
    autosaveTimer.stop();
    loadTimer.stop();
    modelFile = null;
  }

  /** The model has been written to its file: the working copy is what the file says again. */
  void saved() {
    if (modelFile != null) {
      lastWrittenHash = hashOf(currentModel.get());
      createWorkingCopy();
      lastSeenTimestamp = WorkingCopyFiles.workingCopyFor(modelFile).lastModified();
    }
  }

  private void autosave() {
    if (modelFile == null) {
      return;
    }
    ClassmanModel_LIMO model = currentModel.get();
    File workingCopy = WorkingCopyFiles.workingCopyFor(modelFile);
    if (model == null || hashOf(model) == lastWrittenHash || workingCopy.lastModified() > lastSeenTimestamp) {
      return;
    }
    try {
      AtomicTextFile.write(workingCopy.toPath(), ModelFileText.of(model));
      lastWrittenHash = hashOf(model);
      lastSeenTimestamp = workingCopy.lastModified();
    }
    catch (IOException e) {
      tell(AppTexts.WORKING_COPY_FAILED, e.getMessage());
    }
  }

  private void loadIfChanged() {
    if (modelFile == null) {
      return;
    }
    File workingCopy = WorkingCopyFiles.workingCopyFor(modelFile);
    long timestamp = workingCopy.lastModified();
    if (!workingCopy.exists() || timestamp <= lastSeenTimestamp) {
      return;
    }
    lastSeenTimestamp = timestamp;
    try {
      ClassmanModel_LIMO model = LiveModelLoader.loadText(Files.readString(workingCopy.toPath()));
      lastWrittenHash = hashOf(model);
      replaceModel.accept(model);
    }
    catch (IOException e) {
      tell(AppTexts.RELOAD_FAILED, workingCopy + "\n" + e.getMessage());
    }
    catch (ModelLoadException e) {
      tell(AppTexts.RELOAD_FAILED, workingCopy + "\n\n" + e.getMessage());
    }
  }

  private void createWorkingCopy() {
    try {
      WorkingCopyFiles.createWorkingCopyFor(modelFile);
    }
    catch (IOException e) {
      tell(AppTexts.WORKING_COPY_FAILED, e.getMessage());
    }
  }

  private void tell(String title, String message) {
    JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
  }

  private static int hashOf(ClassmanModel_LIMO model) {
    return ModelFileText.of(model).hashCode();
  }
}
