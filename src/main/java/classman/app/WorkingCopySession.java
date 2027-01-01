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
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The working copy of the model file which is open. The model in the window is written to it every few seconds when it
 * has changed, so that an agent can read what the user did, and when something else changes it, which is what the agent
 * does, the model in the window is replaced by what it says. The model file itself is written only when the user saves.
 * The user chooses the interval, which may be never, and whether the changes of the agent are loaded by themselves, see
 * {@link WorkingCopySettings}. Without loading, the model in the window overwrites what the agent has written.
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
  private final Supplier<Integer> autosaveMs;
  private final BooleanSupplier isAutoLoad;
  private final Timer autosaveTimer;
  private final Timer loadTimer;
  private final WorkingCopyWatcher watcher;
  private File modelFile;
  private long lastSeenTimestamp;
  private int lastWrittenHash;

  /**
   * @param currentModel gives the model which the window shows
   * @param replaceModel shows another model in the window instead, one which has been read from the working copy
   * @param settings tell how often the working copy is written, and whether it is loaded when it changes
   */
  WorkingCopySession(Component parent, Supplier<ClassmanModel_LIMO> currentModel, Consumer<ClassmanModel_LIMO> replaceModel,
                     WorkingCopySettings settings) {
    this(parent, currentModel, replaceModel, () -> autosaveMsOf(settings), settings::isAutoLoad, DEBOUNCE_MS);
  }

  /** For tests, which can't wait for the intervals of the application. */
  WorkingCopySession(Component parent, Supplier<ClassmanModel_LIMO> currentModel, Consumer<ClassmanModel_LIMO> replaceModel,
                     int autosaveMs, int debounceMs) {
    this(parent, currentModel, replaceModel, () -> autosaveMs, () -> true, debounceMs);
  }

  private WorkingCopySession(Component parent, Supplier<ClassmanModel_LIMO> currentModel,
                             Consumer<ClassmanModel_LIMO> replaceModel, Supplier<Integer> autosaveMs,
                             BooleanSupplier isAutoLoad, int debounceMs) {
    this.parent = parent;
    this.currentModel = currentModel;
    this.replaceModel = replaceModel;
    this.autosaveMs = autosaveMs;
    this.isAutoLoad = isAutoLoad;
    this.autosaveTimer = new Timer(AUTOSAVE_MS, e -> autosave());
    this.loadTimer = new Timer(debounceMs, e -> loadIfChanged());
    loadTimer.setRepeats(false);
    this.watcher = new WorkingCopyWatcher(() -> SwingUtilities.invokeLater(loadTimer::restart));
  }

  private static Integer autosaveMsOf(WorkingCopySettings settings) {
    Integer seconds = settings.autoSaveSeconds();
    return seconds == null ? null : seconds * 1000;
  }

  /**
   * Starts to work with the working copy of the file.
   * @param model the model which the window shows now
   * @param workingCopyUsed true if the model was read from the working copy and not from the file, which has then to stay
   */
  void start(Path file, ClassmanModel_LIMO model, boolean workingCopyUsed) {
    if (modelFile != null && !modelFile.equals(file.toFile())) {
      WorkingCopyFiles.deleteWorkingCopyFor(modelFile);
    }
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
    restartAutosave();
  }

  /** The user has chosen another interval for writing the working copy, or has switched loading it on or off. Switching
   * it on loads what has changed in the working copy meanwhile. */
  void applySettings() {
    restartAutosave();
    if (isAutoLoad.getAsBoolean()) {
      loadIfChanged();
    }
  }

  private void restartAutosave() {
    Integer interval = autosaveMs.get();
    if (modelFile == null || interval == null) {
      autosaveTimer.stop();
      return;
    }
    autosaveTimer.setDelay(interval);
    autosaveTimer.restart();
  }

  /** Ends working with the file: its working copy is deleted, because the user has saved what counts or has given up
   * the rest, and the model which the window shows next has no file. Nothing happens if there is no file. */
  void stop() {
    autosaveTimer.stop();
    loadTimer.stop();
    WorkingCopyFiles.deleteWorkingCopyFor(modelFile);
    modelFile = null;
  }

  /** The user opens the file which is open again and has given up the model in the window: what the working copy holds
   * is given up with it, so that nobody asks about it. Nothing happens for another file. */
  void discardForReopening(Path file) {
    if (modelFile != null && modelFile.getAbsoluteFile().equals(file.toAbsolutePath().toFile())) {
      WorkingCopyFiles.deleteWorkingCopyFor(modelFile);
    }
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
    boolean isWaitingToBeLoaded = isAutoLoad.getAsBoolean() && workingCopy.lastModified() > lastSeenTimestamp;
    if (model == null || hashOf(model) == lastWrittenHash || isWaitingToBeLoaded) {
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
    if (modelFile == null || !isAutoLoad.getAsBoolean()) {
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
